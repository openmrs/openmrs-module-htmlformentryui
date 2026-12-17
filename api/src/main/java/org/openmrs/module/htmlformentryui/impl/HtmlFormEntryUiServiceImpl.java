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

package org.openmrs.module.htmlformentryui.impl;

import org.openmrs.Encounter;
import org.openmrs.Location;
import org.openmrs.Patient;
import org.openmrs.Visit;
import org.openmrs.api.context.Context;
import org.openmrs.api.impl.BaseOpenmrsService;
import org.openmrs.module.emrapi.adt.AdtService;
import org.openmrs.module.emrapi.adt.exception.EncounterDateAfterVisitStopDateException;
import org.openmrs.module.emrapi.adt.exception.EncounterDateBeforeVisitStartDateException;
import org.openmrs.module.emrapi.encounter.EncounterDomainWrapper;
import org.openmrs.module.htmlformentry.BadFormDesignException;
import org.openmrs.module.htmlformentry.FormEntrySession;
import org.openmrs.module.htmlformentry.HtmlFormEntryUtil;
import org.openmrs.module.htmlformentryui.HtmlFormEntryUiService;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link HtmlFormEntryUiService}.
 */
public class HtmlFormEntryUiServiceImpl extends BaseOpenmrsService implements HtmlFormEntryUiService {
	
	@Override
	@Transactional(rollbackFor = Exception.class)
	public Visit submitForm(FormEntrySession session, Patient patient, Visit visit, Boolean createVisit,
	        Encounter encounter, Encounter formEncounter, Location visitLocation, AdtService adtService)
	        throws EncounterDateBeforeVisitStartDateException, EncounterDateAfterVisitStopDateException,
	        BadFormDesignException {
		// Create a visit if necessary (note that this currently only works in real-time mode)
		if (createVisit != null && createVisit && visit == null) {
			AdtService resolvedAdtService = adtService != null ? adtService : Context.getService(AdtService.class);
			visit = resolvedAdtService.ensureActiveVisit(patient, visitLocation);
			session.getContext().setVisit(visit);
		}
		
		// Attach to the visit if it exists and not already attached
		if (visit != null && (encounter == null || encounter.getVisit() == null)) {
			new EncounterDomainWrapper(formEncounter).attachToVisit(visit);
		}
		
		// Do actual encounter creation/updating
		HtmlFormEntryUtil.getService().applyActions(session);
		return visit;
	}
	
}
