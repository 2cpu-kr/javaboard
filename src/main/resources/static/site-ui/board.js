"use strict";

// Board pages: forms marked data-confirm (e.g. deleting a post) ask before they are sent.
for (const form of document.querySelectorAll("form[data-confirm]")) {
    form.addEventListener("submit", event => {
        if (!window.confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
}
