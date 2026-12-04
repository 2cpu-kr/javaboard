"use strict";

// Dialog behavior shared by admin pages. Buttons marked data-close close their dialog.
// adminDialogs.confirmEach({...}) wires row buttons (data-id and a name attribute) that open a confirm dialog;
// confirming runs action(id), then reloads the page with doneMessage(name) in the header notice.
(() => {
    for (const button of document.querySelectorAll("dialog [data-close]")) {
        button.addEventListener("click", () => button.closest("dialog").close());
    }

    function confirmEach({ buttons, dialog, name, nameKey, errors, confirm, action, doneMessage }) {
        let targetId = null;
        for (const button of document.querySelectorAll(buttons)) {
            button.addEventListener("click", () => {
                if (button.disabled) {
                    return;
                }
                targetId = button.dataset.id;
                name.textContent = button.dataset[nameKey];
                errors.hidden = true;
                dialog.showModal();
            });
        }
        confirm.addEventListener("click", async () => {
            if (!targetId) {
                return;
            }
            confirm.disabled = true;
            try {
                await action(targetId);
                window.adminNotice.reloadWith(doneMessage(name.textContent));
            } catch (error) {
                window.adminApi.showErrors(errors, error);
            } finally {
                confirm.disabled = false;
            }
        });
    }

    window.adminDialogs = { confirmEach };
})();
