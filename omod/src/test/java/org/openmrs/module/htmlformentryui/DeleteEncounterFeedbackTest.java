package org.openmrs.module.htmlformentryui;

import java.io.FileReader;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import org.junit.Before;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DeleteEncounterFeedbackTest {

    private ScriptEngine engine;

    @Before
    public void loadScript() throws Exception {
        engine = new ScriptEngineManager().getEngineByName("JavaScript");
        engine.eval(
            "var confirm, success, failure;" +
            "var successes = [], errors = [];" +
            "var location = { href: 'original' };" +
            "var window = { viewHtmlForm: { returnUrl: '/dashboard'," +
            " deleteSuccessMessage: 'deleted', deleteErrorMessage: 'check status' } };" +
            "var OPENMRS_CONTEXT_PATH = 'openmrs';" +
            "var console = { log: function() {} };" +
            "var $ = function(arg) {" +
            " if (typeof arg === 'function') { arg(); }" +
            " else { return { click: function() {} }; }" +
            "};" +
            "$.post = function(url, data, callback) {" +
            " success = callback;" +
            " return { fail: function(callback) { failure = callback; } };" +
            "};" +
            "var emr = {" +
            " setupConfirmationDialog: function(options) {" +
            "  confirm = options.actions.confirm; return { show: function() {} };" +
            " }," +
            " successMessage: function(message) { successes.push(message); }," +
            " errorMessage: function(message) { errors.push(message); }" +
            "};");
        try (FileReader script = new FileReader(
                "src/main/webapp/resources/scripts/htmlform/viewEncounterWithHtmlForm.js")) {
            engine.eval(script);
        }
    }

    @Test
    public void shouldWaitForTheResponseBeforeReportingSuccess() throws Exception {
        engine.eval("confirm();");
        assertEquals(0, ((Number) engine.eval("successes.length")).intValue());
        assertEquals(0, ((Number) engine.eval("errors.length")).intValue());
        assertEquals("original", engine.eval("location.href"));
    }

    @Test
    public void shouldReportFailureWithoutRedirecting() throws Exception {
        engine.eval("confirm(); failure();");
        assertEquals(0, ((Number) engine.eval("successes.length")).intValue());
        assertEquals("check status", engine.eval("errors[0]"));
        assertEquals("original", engine.eval("location.href"));
    }

    @Test
    public void shouldReportSuccessAndRedirectAfterSuccess() throws Exception {
        engine.eval("confirm(); success();");
        assertEquals("deleted", engine.eval("successes[0]"));
        assertEquals(0, ((Number) engine.eval("errors.length")).intValue());
        assertEquals("/dashboard", engine.eval("location.href"));
    }
}
