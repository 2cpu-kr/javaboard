"use strict";

// The visitor statistics page: the switch that shows today's and this month's visitors in the site sidebar.
const request = window.adminApi.client("../api/admin/visit-stats");
const form = document.querySelector("#sidebar-form");
const errors = document.querySelector("#sidebar-errors");
const save = form.querySelector("button[type=submit]");

form.addEventListener("submit", async event => {
    event.preventDefault();
    save.disabled = true;
    errors.replaceChildren();
    errors.hidden = true;
    try {
        const saved = await request("sidebar", { method: "PUT", json: { show: form.elements.show.checked } });
        window.adminNotice.show(saved.show ? "사이드바에 방문자 수를 보입니다." : "사이드바에서 방문자 수를 숨깁니다.");
    } catch (error) {
        window.adminApi.showErrors(errors, error);
    } finally {
        save.disabled = false;
    }
});
