"use strict";

// Board pages (forms marked data-confirm ask first: site-ui/common.js).
// Buttons marked data-toggle (a comment's "답글" and "수정", a one-line post's "수정" and "취소") open and close the form with that id.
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
            target.querySelector("textarea, input[type=text]")?.focus();
        }
    });
}
