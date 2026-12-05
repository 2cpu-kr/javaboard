"use strict";

// The reports page: the reasons box is saved through PUT ../api/admin/reports/reasons and then shows the list as
// stored (trimmed, repeats and "기타" left out) with its count.
const request = window.adminApi.client("../api/admin/reports/reasons");
const form = document.querySelector("#reasons-form");
const box = form.elements.reasons;
const count = document.querySelector("#reason-count");
const errors = document.querySelector("#reasons-errors");
const save = form.querySelector("button[type=submit]");

box.addEventListener("input", () => {
    count.textContent = new Set(box.value.split(/\r?\n/).map(line => line.trim()).filter(Boolean)).size;
});

form.addEventListener("submit", async event => {
    event.preventDefault();
    save.disabled = true;
    errors.replaceChildren();
    errors.hidden = true;
    try {
        const saved = await request("", { method: "PUT", json: { reasons: box.value } });
        box.value = saved.reasons.join("\n");
        count.textContent = saved.reasons.length;
        window.adminNotice.show("신고 항목을 저장했습니다.");
    } catch (error) {
        window.adminApi.showErrors(errors, error, { reasons: "신고 항목" });
    } finally {
        save.disabled = false;
    }
});
