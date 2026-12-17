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

package org.openmrs.module.htmlformentryui;

import org.openmrs.Encounter;
import org.openmrs.Location;
import org.openmrs.Patient;
import org.openmrs.Visit;
import org.openmrs.api.OpenmrsService;
import org.openmrs.module.emrapi.adt.AdtService;
import org.openmrs.module.emrapi.adt.exception.EncounterDateAfterVisitStopDateException;
import org.openmrs.module.emrapi.adt.exception.EncounterDateBeforeVisitStartDateException;
import org.openmrs.module.htmlformentry.BadFormDesignException;
import org.openmrs.module.htmlformentry.FormEntrySession;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for transactional HTML Form Entry UI operations.
 */
public interface HtmlFormEntryUiService extends OpenmrsService {
	
	/**
	 * Creates a visit if requested, attaches the form encounter to the visit, and applies all form
	 * submission actions within a single transaction so that any failure rolls back visit creation
	 * as well as encounter and observation changes.
	 * 
	 * @param session the prepared form entry session
	 * @param patient the patient for whom the form is being submitted
	 * @param visit an existing visit to attach to, or {@code null}
	 * @param createVisit whether to ensure an active visit when {@code visit} is {@code null}
	 * @param encounter the existing encounter being edited, or {@code null} in enter mode
	 * @param formEncounter the encounter created or updated by the form submission
	 * @param visitLocation the location used when creating an active visit
	 * @param adtService the ADT service used to ensure an active visit
	 * @return the visit associated with the submission, or {@code null} if none
	 * @throws EncounterDateBeforeVisitStartDateException if the encounter date is before the visit
	 *             start date
	 * @throws EncounterDateAfterVisitStopDateException if the encounter date is after the visit
	 *             stop date
	 * @throws BadFormDesignException if applying form actions fails due to invalid form design
	 */
	@Transactional(rollbackFor = Exception.class)
	Visit submitForm(FormEntrySession session, Patient patient, Visit visit, Boolean createVisit, Encounter encounter,
	        Encounter formEncounter, Location visitLocation, AdtService adtService)
	        throws EncounterDateBeforeVisitStartDateException, EncounterDateAfterVisitStopDateException,
	        BadFormDesignException;
	
}
