$(function() {
    var deleteButton = $('#delete-button');
    var submitted = false;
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
                    .done(function() {
                        emr.successMessage(window.viewHtmlFormMessages.deleteSuccessMessage);
                        location.href = window.viewHtmlForm.returnUrl;
                    })
                    .fail(function() {
                        emr.errorMessage(window.viewHtmlFormMessages.deleteErrorMessage);
                    });
            }
        }
    });

    deleteButton.click(function() {
        dialog.show();
    });
});
