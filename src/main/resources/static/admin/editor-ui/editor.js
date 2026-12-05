"use strict";

// The web editor page: the checked features are saved together through PUT ../api/admin/editor.
const request = window.adminApi.client("../api/admin/editor");
const form = document.querySelector("#editor-policy-form");
const errors = document.querySelector("#editor-policy-errors");
const save = form.querySelector("button[type=submit]");

form.addEventListener("submit", async event => {
    event.preventDefault();
    save.disabled = true;
    errors.replaceChildren();
    errors.hidden = true;
    try {
        const allowed = [...form.querySelectorAll("input[name=allowed]:checked")].map(box => box.value);
        await request("", { method: "PUT", json: { allowed } });
        window.adminNotice.reloadWith("웹편집기 설정을 저장했습니다.");
    } catch (error) {
        window.adminApi.showErrors(errors, error, { allowed: "허용할 기능" });
        save.disabled = false;
    }
});
