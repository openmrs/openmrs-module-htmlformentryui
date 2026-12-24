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

const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');
const { test } = require('node:test');
const { runInNewContext } = require('node:vm');

const script = readFileSync(join(__dirname, '../../main/webapp/resources/scripts/htmlform/viewEncounterWithHtmlForm.js'), 'utf8');

function confirmDelete() {
    const page = { requests: [], messages: [], location: { href: '/form' } };
    const button = {
        click(handler) { page.open = handler; },
        hide() { page.hidden = true; }
    };
    const emr = {
        setupConfirmationDialog({ actions }) {
            page.confirm = actions.confirm;
            return {
                show() { page.dialogOpen = true; },
                close() { page.dialogOpen = false; }
            };
        },
        successMessage(text) { page.messages.push(text); },
        errorMessage(text) { page.messages.push(text); }
    };
    function $(arg) {
        if (typeof arg === 'function') return arg();
        assert.equal(arg, '#delete-button');
        return button;
    }
    $.post = (url, data) => {
        page.requests.push({ url, data });
        return {
            done(handler) { page.succeed = handler; return this; },
            fail(handler) { page.fail = handler; return this; }
        };
    };
    const window = {
        viewHtmlForm: { encounterId: 42, htmlFormId: 7, returnUrl: '/dashboard' },
        viewHtmlFormMessages: { deleteSuccessMessage: 'Deleted', deleteErrorMessage: 'Check status' }
    };
    runInNewContext(script, { $, emr, window, location: page.location, OPENMRS_CONTEXT_PATH: 'openmrs' });
    page.open();
    assert.equal(page.dialogOpen, true);
    page.confirm();
    return page;
}

test('pending deletion sends one request without messages and waits for the response', () => {
    const page = confirmDelete();
    page.confirm();
    assert.deepEqual(page.requests, [{
        url: '/openmrs/module/htmlformentry/deleteEncounter.form',
        data: { encounterId: 42, htmlFormId: 7, returnUrl: '/dashboard' }
    }]);
    assert.deepEqual(page.messages, []);
    assert.equal(page.location.href, '/form');
});

test('failure leaves the dialog closed and requires a reload before retrying', () => {
    const page = confirmDelete();
    page.fail();
    assert.equal(page.dialogOpen, false);
    assert.equal(page.hidden, true);
    assert.deepEqual(page.messages, ['Check status']);
    assert.equal(page.location.href, '/form');
    page.confirm();
    assert.equal(page.requests.length, 1);
});

test('an OpenMRS exception returned as JSON with HTTP 200 is not a successful deletion', () => {
    const page = confirmDelete();
    page.succeed({ message: 'Unable to run getter method', stackTrace: [] });
    assert.deepEqual(page.messages, ['Check status']);
    assert.equal(page.location.href, '/form');
    assert.equal(page.dialogOpen, false);
});

test('success redirects immediately and prevents a second deletion', () => {
    const page = confirmDelete();
    page.succeed('<html>Dashboard</html>');
    assert.equal(page.dialogOpen, false);
    assert.equal(page.hidden, true);
    assert.deepEqual(page.messages, ['Deleted']);
    assert.equal(page.location.href, '/dashboard');
    page.confirm();
    assert.equal(page.requests.length, 1);
});
