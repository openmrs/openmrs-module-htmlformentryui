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

import org.openmrs.module.htmlformentry.CustomFormSubmissionAction;
import org.openmrs.module.htmlformentry.FormEntrySession;

/**
 * A post-submission action that always fails, as a disposition action does when it cannot complete.
 * It runs after the encounter has been saved.
 */
public class FailingFormSubmissionAction implements CustomFormSubmissionAction {
	
	public static final String MESSAGE = "Post-submission action failed";
	
	@Override
	public void applyAction(FormEntrySession session) {
		throw new IllegalStateException(MESSAGE);
	}
}
