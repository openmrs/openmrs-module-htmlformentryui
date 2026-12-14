$(function() {
    var dialog = emr.setupConfirmationDialog({
        selector: '#confirm-delete-dialog',
        actions: {
            confirm: function() {
                $.post('/' + OPENMRS_CONTEXT_PATH + '/module/htmlformentry/deleteEncounter.form', window.viewHtmlForm,
                function() {
                    dialog.close();
                    emr.successAlert(window.viewHtmlFormMessages.deleteSuccessMessage, {
                        close: function() {
                            location.href = window.viewHtmlForm.returnUrl;
                        }
                    });
                }).fail(function() {
                    emr.errorMessage(window.viewHtmlFormMessages.deleteErrorMessage);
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
