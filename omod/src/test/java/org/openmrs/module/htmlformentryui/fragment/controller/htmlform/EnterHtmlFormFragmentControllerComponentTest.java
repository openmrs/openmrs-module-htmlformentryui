/*
 * The contents of this file are subject to the OpenMRS Public License
 * Version 1.0 (the "License"); you may not use this file except in
 * compliance with the License. You may obtain a copy of the License at
 * http://license.openmrs.org
 *
 * Software distributed under the License is distributed on an "AS IS"
 * basis, WITHOUT WARRANTY OF ANY KIND, either express or implied. See the
 * License for the specific language governing rights and limitations
 * under the License.
 *
 * Copyright (C) OpenMRS, LLC.  All Rights Reserved.
 */

package org.openmrs.module.htmlformentryui.fragment.controller.htmlform;

import org.hamcrest.Matchers;
import org.hamcrest.core.IsCollectionContaining;
import org.joda.time.DateMidnight;
import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.openmrs.Encounter;
import org.openmrs.Obs;
import org.openmrs.Patient;
import org.openmrs.Person;
import org.openmrs.Provider;
import org.openmrs.Visit;
import org.openmrs.api.EncounterService;
import org.openmrs.api.FormService;
import org.openmrs.api.LocationService;
import org.openmrs.api.PatientService;
import org.openmrs.api.PersonService;
import org.openmrs.api.ProviderService;
import org.openmrs.api.VisitService;
import org.openmrs.module.appframework.feature.FeatureToggleProperties;
import org.openmrs.module.appui.TestUiUtils;
import org.openmrs.module.appui.UiSessionContext;
import org.openmrs.module.emrapi.adt.AdtService;
import org.openmrs.module.htmlformentry.BadFormDesignException;
import org.openmrs.module.htmlformentry.FormEntrySession;
import org.openmrs.module.htmlformentry.HtmlForm;
import org.openmrs.module.htmlformentry.HtmlFormEntryService;
import org.openmrs.module.htmlformentryui.HtmlFormEntryUiService;
import org.openmrs.ui.framework.FormatterImpl;
import org.openmrs.ui.framework.SimpleObject;
import org.openmrs.ui.framework.UiUtils;
import org.openmrs.ui.framework.fragment.FragmentConfiguration;
import org.openmrs.ui.framework.fragment.FragmentModel;
import org.openmrs.ui.framework.resource.ResourceFactory;
import org.openmrs.web.test.BaseModuleWebContextSensitiveTest;
import org.powermock.reflect.Whitebox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.hibernate.FlushMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.orm.hibernate4.SessionHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.ResourceHolderSupport;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.openmrs.GlobalProperty;
import org.openmrs.api.context.Context;
import org.openmrs.module.htmlformentryui.HtmlFormEntryUiConstants;
import uk.co.it.modular.hamcrest.date.DateMatchers;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 *
 */
public class EnterHtmlFormFragmentControllerComponentTest extends BaseModuleWebContextSensitiveTest {
	
	@Qualifier("personService")
	@Autowired
	PersonService personService;
	
	@Qualifier("patientService")
	@Autowired
	PatientService patientService;
	
	@Qualifier("locationService")
	@Autowired
	LocationService locationService;
	
	@Qualifier("providerService")
	@Autowired
	ProviderService providerService;
	
	@Qualifier("htmlFormEntryService")
	@Autowired
	HtmlFormEntryService htmlFormEntryService;
	
	@Qualifier("formService")
	@Autowired
	FormService formService;
	
	@Qualifier("encounterService")
	@Autowired
	EncounterService encounterService;
	
	@Qualifier("adtService")
	@Autowired
	AdtService adtService;
	
	@Qualifier("visitService")
	@Autowired
	VisitService visitService;
	
	@Qualifier("featureToggles")
	@Autowired
	FeatureToggleProperties featureToggles;
	
	@Qualifier("sessionFactory")
	@Autowired
	SessionFactory sessionFactory;
	
	@Qualifier("messageSource")
	@Autowired
	MessageSource messageSource;
	
	@Qualifier("transactionManager")
	@Autowired
	PlatformTransactionManager transactionManager;
	
	ResourceFactory resourceFactory;
	
	UiUtils ui;
	
	UiSessionContext sessionContext;
	
	public static final String FORM_DEFINITION = "<htmlform formUuid=\"form-uuid\" formName=\"Form Name\" formVersion=\"1.0\" formEncounterType=\"61ae96f4-6afe-4351-b6f8-cd4fc383cce1\">Weight:<obs id=\"weight\" conceptId=\"5089\"/> <encounterDate /> <encounterLocation/> <encounterProvider/></htmlform>";
	
	public static final String FEATURE_TOGGLE_TEST_FORM_DEFINITION = "<htmlform formUuid=\"form-uuid\" formName=\"Form Name\" formVersion=\"1.0\" formEncounterType=\"61ae96f4-6afe-4351-b6f8-cd4fc383cce1\"> <includeIf velocityTest=\"$featureToggles.isFeatureEnabled('someFeatureToggle')\"> featureToggledOn </includeIf>"
	        + "<encounterDate/> <encounterLocation/> <encounterProvider/></htmlform>";
	
	public static final String FAILING_FORM_DEFINITION = "<htmlform formUuid=\"failing-form-uuid\" formName=\"Failing Form\" formVersion=\"1.0\" formEncounterType=\"61ae96f4-6afe-4351-b6f8-cd4fc383cce1\">"
	        + "<postSubmissionAction class=\""
	        + FailingFormSubmissionAction.class.getName()
	        + "\"/>"
	        + "Weight:<obs id=\"weight\" conceptId=\"5089\"/> <encounterDate /> <encounterLocation/> <encounterProvider/></htmlform>";
	
	private EnterHtmlFormFragmentController controller;
	
	@Before
	public void before() throws Exception {
		
		executeDataSet("enterHtmlFormFragmentControllerTestDataset.xml");
		resourceFactory = mock(ResourceFactory.class);
		when(resourceFactory.getResourceAsString("emr", "htmlforms/vitals.xml")).thenReturn(FORM_DEFINITION);
		when(resourceFactory.getResourceAsString("emr", "htmlforms/failing.xml")).thenReturn(FAILING_FORM_DEFINITION);
		
		sessionContext = mock(UiSessionContext.class);
		when(sessionContext.getSessionLocation()).thenReturn(locationService.getLocation(2));
		
		ui = new TestUiUtils();
		
		FormatterImpl formatter = (FormatterImpl) Whitebox.getInternalState(ui, "formatter");
		Whitebox.setInternalState(formatter, "messageSource", messageSource);
		
		controller = new EnterHtmlFormFragmentController();
	}
	
	@Test
	public void testDefiningAnHtmlFormInUiResource() throws Exception {
		
		FragmentModel model = new FragmentModel();
		Patient patient = new Patient();
		String resourcePath = "emr:htmlforms/vitals.xml";
		
		FragmentConfiguration config = new FragmentConfiguration();
		config.put("patient", patient);
		config.put("definitionUiResource", resourcePath);
		
		controller.controller(config, sessionContext, ui, htmlFormEntryService, adtService, formService, resourceFactory,
		    featureToggles, patient, null, null, null, null, resourcePath, null, null, null, null, null, true, model, null);
		
		FormEntrySession command = (FormEntrySession) model.getAttribute("command");
		String html = command.getHtmlToDisplay();
		assertThat(html, Matchers.containsString("name=\"w2\""));
		assertThat(html, Matchers.containsString("onBlur=\"checkNumber("));
	}
	
	@Test
	public void testSubmittingHtmlFormDefinedInUiResource() throws Exception {
		
		// first, ensure the form is created and persisted, by calling the controller display method
		testDefiningAnHtmlFormInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		
		// make "Hippocrates" a provider
		Provider provider = new Provider();
		provider.setPerson(personService.getPerson(502));
		providerService.saveProvider(provider);
		
		Patient patient = patientService.getPatient(6); // patient with a visit
		assertThat(encounterService.getEncountersByPatient(patient).size(), Matchers.is(0));
		
		String dateString = "2012-12-17";
		Date date = new SimpleDateFormat("yyyy-MM-dd").parse(dateString);
		
		Visit visit = visitService.getVisit(4);
		// set the visit start and stop time for testing
		visit.setStartDatetime(new DateTime(2012, 12, 15, 0, 0, 0, 0).toDate());
		visit.setStopDatetime(new DateTime(2012, 12, 18, 0, 0, 0, 0).toDate());
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", "70"); // weight in kg
		request.addParameter("w3", dateString); // date
		request.addParameter("w5", "2"); // location = Xanadu
		request.addParameter("w7", "502"); // provider = Hippocrates
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, null, visit, null, null, adtService,
		    featureToggles, ui, request);
		assertThat((Boolean) result.get("success"), Matchers.is(Boolean.TRUE));
		assertThat(encounterService.getEncountersByPatient(patient).size(), Matchers.is(1));
		Encounter created = encounterService.getEncountersByPatient(patient).get(0);
		assertThat(created.getEncounterDatetime(), Matchers.is(date));
		assertThat(created.getLocation().getId(), Matchers.is(2));
		assertThat(created.getProvidersByRoles().values().iterator().next(), IsCollectionContaining.hasItem(provider));
		assertThat(created.getAllObs().size(), Matchers.is(1));
		Obs weightObs = created.getAllObs().iterator().next();
		assertThat(weightObs.getConcept().getId(), Matchers.is(5089));
		assertThat(weightObs.getValueNumeric(), Matchers.is(Double.valueOf(70d)));
		assertNotNull(created.getVisit());
	}
	
	/**
	 * HTML-899: a post-submission action that fails runs after the encounter and its obs were
	 * saved. The whole submission must be one transaction, so that failure rolls back the encounter
	 * too, and the error is still returned. This test runs inside the test's own transaction, so it
	 * checks that the failure marks that transaction for rollback (without the fix, the encounter
	 * is saved by its own service call and nothing is rolled back).
	 */
	@Test
	public void testSubmittingWhenAPostSubmissionActionFailsShouldRollBackTheWholeSubmission() throws Exception {
		FragmentModel model = new FragmentModel();
		Patient patient = patientService.getPatient(6); // patient with a visit
		String resourcePath = "emr:htmlforms/failing.xml";
		FragmentConfiguration config = new FragmentConfiguration();
		config.put("patient", patient);
		config.put("definitionUiResource", resourcePath);
		controller.controller(config, sessionContext, ui, htmlFormEntryService, adtService, formService, resourceFactory,
		    featureToggles, patient, null, null, null, null, resourcePath, null, null, null, null, null, true, model, null);
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("failing-form-uuid"));
		
		Provider provider = new Provider();
		provider.setPerson(personService.getPerson(502));
		providerService.saveProvider(provider);
		
		Visit visit = visitService.getVisit(4);
		visit.setStartDatetime(new DateTime(2012, 12, 15, 0, 0, 0, 0).toDate());
		visit.setStopDatetime(new DateTime(2012, 12, 18, 0, 0, 0, 0).toDate());
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", "70"); // weight in kg
		request.addParameter("w3", "2012-12-17"); // date
		request.addParameter("w5", "2"); // location = Xanadu
		request.addParameter("w7", "502"); // provider = Hippocrates
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, null, visit, null, null, adtService,
		    featureToggles, ui, request);
		
		assertThat((Boolean) result.get("success"), Matchers.is(Boolean.FALSE));
		assertThat(result.get("errors").toString(), Matchers.containsString(FailingFormSubmissionAction.MESSAGE));
		// the Hibernate transaction manager records a participating transaction's rollback on the session holder
		ResourceHolderSupport sessionHolder = (ResourceHolderSupport) TransactionSynchronizationManager
		        .getResource(sessionFactory);
		assertThat("the failed submission is rolled back", sessionHolder.isRollbackOnly(), Matchers.is(Boolean.TRUE));
	}
	
	@Test
	public void testEditSubmissionShouldBeRejectedIfEncounterChangedSinceFormWasOpened() throws Exception {
		testSubmittingHtmlFormDefinedInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		Patient patient = patientService.getPatient(6);
		Encounter encounter = encounterService.getEncountersByPatient(patient).get(0);
		long openedAt = FormEntrySession.getEncounterModifiedDate(encounter) - 1000; // page loaded before the last save
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, encounter, encounter.getVisit(), null, null,
		    adtService, featureToggles, ui, editRequest("80", openedAt));
		
		assertThat((Boolean) result.get("success"), is(Boolean.FALSE));
		assertThat(((Map<?, ?>) result.get("errors")).get("general-form-error"),
		    is((Object) "htmlformentryui.encounterModifiedSinceFormOpened"));
		assertThat(encounter.getAllObs().size(), is(1));
		assertThat(encounter.getAllObs().iterator().next().getValueNumeric(), is(70d));
	}
	
	@Test
	public void testEditSubmissionShouldBeSavedIfEncounterUnchangedSinceFormWasOpened() throws Exception {
		testSubmittingHtmlFormDefinedInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		Patient patient = patientService.getPatient(6);
		Encounter encounter = encounterService.getEncountersByPatient(patient).get(0);
		long openedAt = FormEntrySession.getEncounterModifiedDate(encounter);
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, encounter, encounter.getVisit(), null, null,
		    adtService, featureToggles, ui, editRequest("80", openedAt));
		
		assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
		assertThat(encounter.getAllObs().size(), is(1));
		assertThat(encounter.getAllObs().iterator().next().getValueNumeric(), is(80d));
	}
	
	@Test
	public void testEditSubmissionShouldBeSavedIfNoEncounterModifiedTimestampIsPosted() throws Exception {
		testSubmittingHtmlFormDefinedInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		Patient patient = patientService.getPatient(6);
		Encounter encounter = encounterService.getEncountersByPatient(patient).get(0);
		MockHttpServletRequest request = editRequest("80", 0);
		request.removeParameter("encounterModifiedTimestamp");
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, encounter, encounter.getVisit(), null, null,
		    adtService, featureToggles, ui, request);
		
		assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
		assertThat(encounter.getAllObs().iterator().next().getValueNumeric(), is(80d));
	}
	
	private MockHttpServletRequest editRequest(String weight, long encounterModifiedTimestamp) {
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", weight); // weight in kg
		request.addParameter("w3", "2012-12-17"); // date
		request.addParameter("w5", "2"); // location = Xanadu
		request.addParameter("w7", "502"); // provider = Hippocrates
		request.addParameter("encounterModifiedTimestamp", String.valueOf(encounterModifiedTimestamp));
		return request;
	}
	
	@Test
	public void testSubmittingHtmlFormDefinedInUiResourceShouldCreateOpenVisit() throws Exception {
		
		// first, ensure the form is created and persisted, by calling the controller display method
		testDefiningAnHtmlFormInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		
		// make "Hippocrates" a provider
		Provider provider = new Provider();
		provider.setPerson(personService.getPerson(502));
		providerService.saveProvider(provider);
		
		Patient patient = patientService.getPatient(8);
		assertThat(encounterService.getEncountersByPatient(patient).size(), is(0));
		
		Date date = new DateMidnight().toDate();
		String dateString = new SimpleDateFormat("yyyy-MM-dd").format(date);
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", "70"); // weight in kg
		request.addParameter("w3", dateString); // date
		request.addParameter("w5", "2"); // location = Xanadu
		request.addParameter("w7", "502"); // provider = Hippocrates
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, null, null, true, null, adtService,
		    featureToggles, ui, request);
		assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
		assertThat(encounterService.getEncountersByPatient(patient).size(), is(1));
		Encounter created = encounterService.getEncountersByPatient(patient).get(0);
		
		assertNotNull(created.getVisit());
		assertThat(created.getEncounterDatetime(), DateMatchers.within(2, TimeUnit.SECONDS, new Date()));
		assertThat(created.getVisit().getStartDatetime(), DateMatchers.within(2, TimeUnit.SECONDS, new Date()));
		assertNull(created.getVisit().getStopDatetime());
	}
	
	@Test
	public void testSubmittingHtmlFormDefinedInUiResourceShouldAssociateWithExistingVisit() throws Exception {
		
		// first, ensure the form is created and persisted, by calling the controller display method
		testDefiningAnHtmlFormInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		
		// make "Hippocrates" a provider
		Provider provider = new Provider();
		provider.setPerson(personService.getPerson(502));
		providerService.saveProvider(provider);
		
		Patient patient = patientService.getPatient(8);
		assertThat(encounterService.getEncountersByPatient(patient).size(), is(0));
		
		Visit visit = visitService.getVisit(1001);
		
		Date date = new DateMidnight(2012, 1, 20).toDate();
		String dateString = new SimpleDateFormat("yyyy-MM-dd").format(date);
		
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", "70"); // weight in kg
		request.addParameter("w3", dateString); // date
		request.addParameter("w5", "2"); // location = Xanadu
		request.addParameter("w7", "502"); // provider = Hippocrates
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, null, visit, true, null, adtService,
		    featureToggles, ui, request);
		assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
		assertThat(encounterService.getEncountersByPatient(patient).size(), is(1));
		Encounter created = encounterService.getEncountersByPatient(patient).get(0);
		
		assertNotNull(created.getVisit());
		assertThat(created.getVisit(), is(visit));
		assertThat(created.getEncounterDatetime(), is(visit.getStartDatetime())); // make sure the encounter date has been shifted to match the visit start time of 10:10:10
	}
	
	@Test
	public void testFeatureTogglingViaVelocityShouldNotShowFeatureIfToggledOff() throws Exception {
		FragmentModel model = new FragmentModel();
		Patient patient = new Patient();
		String resourcePath = "emr:htmlforms/featureTogglesTest.xml";
		when(resourceFactory.getResourceAsString("emr", "htmlforms/featureTogglesTest.xml")).thenReturn(
		    FEATURE_TOGGLE_TEST_FORM_DEFINITION);
		
		// overrride the feature toggles service with a mock
		featureToggles = mock(FeatureToggleProperties.class);
		when(featureToggles.isFeatureEnabled("someFeatureToggle")).thenReturn(false);
		
		FragmentConfiguration config = new FragmentConfiguration();
		config.put("patient", patient);
		config.put("definitionUiResource", resourcePath);
		
		controller.controller(config, sessionContext, ui, htmlFormEntryService, adtService, formService, resourceFactory,
		    featureToggles, patient, null, null, null, null, resourcePath, null, null, null, null, null, true, model, null);
		
		FormEntrySession command = (FormEntrySession) model.getAttribute("command");
		String html = command.getHtmlToDisplay();
		assertThat(html, Matchers.not(Matchers.containsString("featureToggledOn")));
	}
	
	@Test
	public void testFeatureTogglingViaVelocityShouldShowFeatureIfToggledOn() throws Exception {
		FragmentModel model = new FragmentModel();
		Patient patient = new Patient();
		String resourcePath = "emr:htmlforms/featureTogglesTest.xml";
		when(resourceFactory.getResourceAsString("emr", "htmlforms/featureTogglesTest.xml")).thenReturn(
		    FEATURE_TOGGLE_TEST_FORM_DEFINITION);
		
		// overrride the feature toggles service with a mock
		featureToggles = mock(FeatureToggleProperties.class);
		when(featureToggles.isFeatureEnabled("someFeatureToggle")).thenReturn(true);
		
		FragmentConfiguration config = new FragmentConfiguration();
		config.put("patient", patient);
		config.put("definitionUiResource", resourcePath);
		
		controller.controller(config, sessionContext, ui, htmlFormEntryService, adtService, formService, resourceFactory,
		    featureToggles, patient, null, null, null, null, resourcePath, null, null, null, null, null, true, model, null);
		
		FormEntrySession command = (FormEntrySession) model.getAttribute("command");
		String html = command.getHtmlToDisplay();
		assertThat(html, Matchers.containsString("featureToggledOn"));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldUseSessionTimeoutAndDefaultWarningWhenGlobalPropertyNotSet() {
		FragmentModel model = setupSessionExpiryModel(1800);
		
		assertThat(model.getAttribute("sessionTimeoutSeconds"), is((Object) 1800));
		assertThat(model.getAttribute("sessionExpiryWarningSeconds"),
		    is((Object) HtmlFormEntryUiConstants.DEFAULT_SESSION_EXPIRY_WARNING_SECONDS));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldUseWarningFromGlobalProperty() {
		setSessionExpiryWarningGlobalProperty("120");
		
		FragmentModel model = setupSessionExpiryModel(1800);
		
		assertThat(model.getAttribute("sessionExpiryWarningSeconds"), is((Object) 120));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldAllowDisablingTheWarning() {
		setSessionExpiryWarningGlobalProperty("0");
		
		FragmentModel model = setupSessionExpiryModel(1800);
		
		assertThat(model.getAttribute("sessionExpiryWarningSeconds"), is((Object) 0));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldFallBackToDefaultWarningWhenGlobalPropertyIsInvalid() {
		setSessionExpiryWarningGlobalProperty("one minute");
		
		FragmentModel model = setupSessionExpiryModel(1800);
		
		assertThat(model.getAttribute("sessionExpiryWarningSeconds"),
		    is((Object) HtmlFormEntryUiConstants.DEFAULT_SESSION_EXPIRY_WARNING_SECONDS));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldNotTrackSessionThatNeverExpires() {
		FragmentModel model = setupSessionExpiryModel(-1);
		
		assertThat(model.getAttribute("sessionTimeoutSeconds"), is((Object) 0));
	}
	
	@Test
	public void setupSessionExpiryModel_shouldNotTrackSessionWhenThereIsNoSession() {
		FragmentModel model = new FragmentModel();
		
		controller.setupSessionExpiryModel(model, null);
		
		assertThat(model.getAttribute("sessionTimeoutSeconds"), is((Object) 0));
	}
	
	private FragmentModel setupSessionExpiryModel(int maxInactiveIntervalSeconds) {
		MockHttpSession httpSession = new MockHttpSession();
		httpSession.setMaxInactiveInterval(maxInactiveIntervalSeconds);
		FragmentModel model = new FragmentModel();
		controller.setupSessionExpiryModel(model, httpSession);
		return model;
	}
	
	/**
	 * HTML-901: when createVisit=true and a post-submission action fails outside an outer
	 * transaction, the newly created visit must be rolled back along with the encounter and obs.
	 */
	@Test
	public void testSubmittingWithCreateVisitShouldRollBackVisitWhenPostSubmissionActionFails() throws Exception {
		testCreateVisitFailureLeavesNoVisit("emr:htmlforms/failing.xml", "failing-form-uuid", new DateMidnight().toDate(),
		    FailingFormSubmissionAction.MESSAGE);
	}
	
	/**
	 * HTML-901: when createVisit=true and attaching the encounter fails due to an encounter date
	 * before the newly created visit's start date, the new visit must be rolled back and the
	 * validation error returned.
	 */
	@Test
	public void testSubmittingWithCreateVisitShouldRollBackVisitWhenAttachToVisitFails() throws Exception {
		testCreateVisitFailureLeavesNoVisit("emr:htmlforms/vitals.xml", "form-uuid", new DateMidnight(2012, 1, 20).toDate(),
		    "htmlformentryui.datetimeAfterVisitDate");
	}
	
	/**
	 * HTML-901: when createVisit=true outside an outer transaction and submission succeeds, a new
	 * open visit is committed and attached to the encounter.
	 */
	@Test
	public void testSubmittingWithCreateVisitShouldCreateVisitOutsideATransaction() throws Exception {
		prepareFormInDb("emr:htmlforms/vitals.xml");
		ensureHippocratesProvider();
		Patient patient = patientService.getPatient(8);
		int visitsBefore = visitService.getVisitsByPatient(patient).size();
		int encountersBefore = encounterService.getEncountersByPatient(patient).size();
		
		final MockHttpServletRequest request = buildVitalsSubmitRequest(new DateMidnight().toDate());
		
		getConnection().commit();
		try {
			SimpleObject result = executeWithOpenSessionOutsideTransaction(new TransactionCallback<SimpleObject>() {
				
				@Override
				public SimpleObject doInTransaction(TransactionStatus status) {
					try {
						Patient submitPatient = patientService.getPatient(8);
						HtmlForm submitForm = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
						when(sessionContext.getSessionLocation()).thenReturn(locationService.getLocation(2));
						return controller.submit(sessionContext, submitPatient, submitForm, null, null, true, null,
						    adtService, featureToggles, ui, request);
					}
					catch (Exception e) {
						throw new RuntimeException(e);
					}
				}
			});
			
			assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
			Context.clearSession();
			Patient reloadedPatient = patientService.getPatient(8);
			assertThat(visitService.getVisitsByPatient(reloadedPatient).size(), is(visitsBefore + 1));
			assertThat(encounterService.getEncountersByPatient(reloadedPatient).size(), is(encountersBefore + 1));
			assertNotNull(encounterService.getEncountersByPatient(reloadedPatient).get(encountersBefore).getVisit());
		}
		finally {
			deleteAllData();
		}
	}
	
	/**
	 * HTML-901: when createVisit=true and applyActions throws a checked exception (such as
	 * BadFormDesignException), the newly created visit must be rolled back too.
	 */
	@Test
	public void testSubmittingWithCreateVisitShouldRollBackVisitWhenApplyActionsThrowsCheckedException() throws Exception {
		prepareFormInDb("emr:htmlforms/vitals.xml");
		Patient patient = patientService.getPatient(8);
		final int visitsBefore = visitService.getVisitsByPatient(patient).size();
		final int encountersBefore = encounterService.getEncountersByPatient(patient).size();
		
		getConnection().commit();
		try {
			Exception thrown = executeWithOpenSessionOutsideTransaction(new TransactionCallback<Exception>() {
				
				@Override
				public Exception doInTransaction(TransactionStatus status) {
					try {
						Patient submitPatient = patientService.getPatient(8);
						HtmlForm submitForm = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
						FormEntrySession session = new FormEntrySession(submitPatient, submitForm, new MockHttpSession());
						session.prepareForSubmit();
						Encounter encounter = new Encounter();
						encounter.setPatient(submitPatient);
						encounter.setEncounterDatetime(new Date());
						encounter.setLocation(locationService.getLocation(2));
						encounter.setEncounterType(encounterService.getEncounterType(1));
						session.getSubmissionActions().setEncountersToCreate(Collections.singletonList(encounter));
						session.getSubmissionActions().setPersonsToCreate(Collections.singletonList((Person) new Patient()));
						Context.getService(HtmlFormEntryUiService.class).submitForm(session, submitPatient, null,
						    Boolean.TRUE, null, encounter, locationService.getLocation(2), adtService);
						return null;
					}
					catch (Exception e) {
						return e;
					}
				}
			});
			
			assertThat(thrown, Matchers.instanceOf(BadFormDesignException.class));
			Context.clearSession();
			Patient reloadedPatient = patientService.getPatient(8);
			assertThat(visitService.getVisitsByPatient(reloadedPatient).size(), is(visitsBefore));
			assertThat(encounterService.getEncountersByPatient(reloadedPatient).size(), is(encountersBefore));
		}
		finally {
			deleteAllData();
		}
	}
	
	/**
	 * HTML-901: when createVisit=false and no visit is passed, saving creates the encounter without
	 * creating a visit.
	 */
	@Test
	public void testSubmittingWithCreateVisitFalseShouldNotCreateVisit() throws Exception {
		testDefiningAnHtmlFormInUiResource();
		HtmlForm hf = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid("form-uuid"));
		ensureHippocratesProvider();
		Patient patient = patientService.getPatient(8);
		int visitsBefore = visitService.getVisitsByPatient(patient).size();
		int encountersBefore = encounterService.getEncountersByPatient(patient).size();
		
		SimpleObject result = controller.submit(sessionContext, patient, hf, null, null, false, null, adtService,
		    featureToggles, ui, buildVitalsSubmitRequest(new DateMidnight().toDate()));
		assertThat((Boolean) result.get("success"), is(Boolean.TRUE));
		assertThat(visitService.getVisitsByPatient(patient).size(), is(visitsBefore));
		assertThat(encounterService.getEncountersByPatient(patient).size(), is(encountersBefore + 1));
		assertNull(encounterService.getEncountersByPatient(patient).get(encountersBefore).getVisit());
	}
	
	private void testCreateVisitFailureLeavesNoVisit(String resourcePath, final String formUuid, Date encounterDate,
	        String expectedErrorSubstring) throws Exception {
		prepareFormInDb(resourcePath);
		ensureHippocratesProvider();
		Patient patient = patientService.getPatient(8);
		int visitsBefore = visitService.getVisitsByPatient(patient).size();
		int encountersBefore = encounterService.getEncountersByPatient(patient).size();
		
		final MockHttpServletRequest request = buildVitalsSubmitRequest(encounterDate);
		
		getConnection().commit();
		try {
			SimpleObject result = executeWithOpenSessionOutsideTransaction(new TransactionCallback<SimpleObject>() {
				
				@Override
				public SimpleObject doInTransaction(TransactionStatus status) {
					try {
						Patient submitPatient = patientService.getPatient(8);
						HtmlForm submitForm = htmlFormEntryService.getHtmlFormByForm(formService.getFormByUuid(formUuid));
						when(sessionContext.getSessionLocation()).thenReturn(locationService.getLocation(2));
						return controller.submit(sessionContext, submitPatient, submitForm, null, null, true, null,
						    adtService, featureToggles, ui, request);
					}
					catch (Exception e) {
						throw new RuntimeException(e);
					}
				}
			});
			
			assertThat((Boolean) result.get("success"), is(Boolean.FALSE));
			assertThat(result.get("errors").toString(), Matchers.containsString(expectedErrorSubstring));
			Context.clearSession();
			Patient reloadedPatient = patientService.getPatient(8);
			assertThat(visitService.getVisitsByPatient(reloadedPatient).size(), is(visitsBefore));
			assertThat(encounterService.getEncountersByPatient(reloadedPatient).size(), is(encountersBefore));
		}
		finally {
			deleteAllData();
		}
	}
	
	private void prepareFormInDb(String resourcePath) throws Exception {
		FragmentModel model = new FragmentModel();
		Patient patient = new Patient();
		FragmentConfiguration config = new FragmentConfiguration();
		config.put("patient", patient);
		config.put("definitionUiResource", resourcePath);
		controller.controller(config, sessionContext, ui, htmlFormEntryService, adtService, formService, resourceFactory,
		    featureToggles, patient, null, null, null, null, resourcePath, null, null, null, null, null, true, model, null);
	}
	
	private void ensureHippocratesProvider() {
		Provider provider = new Provider();
		provider.setPerson(personService.getPerson(502));
		providerService.saveProvider(provider);
	}
	
	private MockHttpServletRequest buildVitalsSubmitRequest(Date encounterDate) {
		String dateString = new SimpleDateFormat("yyyy-MM-dd").format(encounterDate);
		MockHttpServletRequest request = new MockHttpServletRequest();
		request.addParameter("w2", "70");
		request.addParameter("w3", dateString);
		request.addParameter("w5", "2");
		request.addParameter("w7", "502");
		return request;
	}
	
	private <T> T executeWithOpenSessionOutsideTransaction(final TransactionCallback<T> callback) {
		TransactionTemplate outsideATransaction = new TransactionTemplate(transactionManager);
		outsideATransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_NOT_SUPPORTED);
		return outsideATransaction.execute(new TransactionCallback<T>() {
			
			@Override
			public T doInTransaction(TransactionStatus status) {
				Session hibernateSession = sessionFactory.openSession();
				hibernateSession.setFlushMode(FlushMode.MANUAL);
				TransactionSynchronizationManager.bindResource(sessionFactory, new SessionHolder(hibernateSession));
				try {
					return callback.doInTransaction(status);
				}
				finally {
					TransactionSynchronizationManager.unbindResourceIfPossible(sessionFactory);
					if (hibernateSession.isOpen()) {
						hibernateSession.close();
					}
				}
			}
		});
	}
	
	private void setSessionExpiryWarningGlobalProperty(String value) {
		Context.getAdministrationService().saveGlobalProperty(
		    new GlobalProperty(HtmlFormEntryUiConstants.GP_SESSION_EXPIRY_WARNING_SECONDS, value));
	}
	
}
