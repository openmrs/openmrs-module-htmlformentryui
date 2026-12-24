$(function() {
    var deleteButton = $('#delete-button');
    var submitted = false;

    function showDeleteError() {
        emr.errorMessage(window.viewHtmlFormMessages.deleteErrorMessage);
    }

    var dialog = emr.setupConfirmationDialog({
        selector: '#confirm-delete-dialog',
        actions: {
            confirm: function() {
                if (submitted) {
                    return;
                }
                // A failed response can still mean the deletion was committed. Require a reload to retry.
                submitted = true;
                deleteButton.hide();
                dialog.close();
                $.post('/' + OPENMRS_CONTEXT_PATH + '/module/htmlformentry/deleteEncounter.form', window.viewHtmlForm)
                    .done(function(response) {
                        // OpenMRS can serialize an exception as JSON with HTTP 200 instead of redirecting.
                        if (response && Array.isArray(response.stackTrace)) {
                            showDeleteError();
                            return;
                        }
                        emr.successMessage(window.viewHtmlFormMessages.deleteSuccessMessage);
                        location.href = window.viewHtmlForm.returnUrl;
                    })
                    .fail(showDeleteError);
            }
        }
    });

    deleteButton.click(function() {
        dialog.show();
    });
});
