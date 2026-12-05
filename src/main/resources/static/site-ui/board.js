"use strict";

// Board pages: forms marked data-confirm (e.g. deleting a post) ask before they are sent.
for (const form of document.querySelectorAll("form[data-confirm]")) {
    form.addEventListener("submit", event => {
        if (!window.confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
}

// Buttons marked data-toggle (a comment's "답글" and "수정") open and close the form with that id.
for (const button of document.querySelectorAll("button[data-toggle]")) {
    const target = document.getElementById(button.dataset.toggle);
    if (!target) {
        continue;
    }
    button.setAttribute("aria-controls", target.id);
    button.setAttribute("aria-expanded", String(!target.hidden));
    button.addEventListener("click", () => {
        target.hidden = !target.hidden;
        button.setAttribute("aria-expanded", String(!target.hidden));
        if (!target.hidden) {
            target.querySelector("textarea")?.focus();
        }
    });
}
