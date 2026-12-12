$(function() {
    var dialog = emr.setupConfirmationDialog({
        selector: '#confirm-delete-dialog',
        actions: {
            confirm: function() {
                $.post('/' + OPENMRS_CONTEXT_PATH + '/module/htmlformentry/deleteEncounter.form', window.viewHtmlForm,
                function() {
                    emr.successMessage(window.viewHtmlForm.deleteSuccessMessage);
                    location.href = window.viewHtmlForm.returnUrl;
                }).fail(function() {
                    emr.errorMessage(window.viewHtmlForm.deleteErrorMessage);
                });
                console.log("yes");              
            },
            cancel: function() {
                console.log("no");
            }
        }
    });

    $('#delete-button').click(function() {
        dialog.show();
    });
});