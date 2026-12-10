"use strict";

// The Cloudflare Turnstile part of the bot block page, saved through PUT ../api/admin/bot-block/turnstile. The secret
// key box is sent only when something was typed (empty keeps the saved key, which is never shown).
(() => {
    const request = window.adminApi.client("../api/admin/bot-block/turnstile");
    const form = document.querySelector("#turnstile-form");
    if (!form) {
        return;
    }
    const errors = document.querySelector("#turnstile-errors");
    const save = form.querySelector("button[type=submit]");
    const labels = {
        enabled: "사용", siteKey: "사이트 키", secretKey: "비밀 키", places: "확인할 곳",
        passHours: "다시 확인(시간)", exemptAgents: "첫 방문 확인 없이 통과할 User-Agent",
        failOpenPlaces: "장애 때 통과시킬 곳", failOpenMinutes: "장애 때 통과 유지(분)"
    };

    form.addEventListener("submit", async event => {
        event.preventDefault();
        save.disabled = true;
        errors.replaceChildren();
        errors.hidden = true;
        try {
            await request("", {
                method: "PUT",
                json: {
                    enabled: form.elements.enabled.checked,
                    siteKey: form.elements.siteKey.value,
                    secretKey: form.elements.secretKey.value,
                    places: [...form.querySelectorAll(".turnstile-place:checked")].map(box => box.value),
                    passHours: form.elements.passHours.value,
                    exemptAgents: form.elements.exemptAgents.value,
                    failOpenPlaces: [...form.querySelectorAll(".turnstile-fail-open:checked")].map(box => box.value),
                    failOpenMinutes: form.elements.failOpenMinutes.value
                }
            });
            window.adminNotice.reloadWith("Cloudflare Turnstile 설정을 저장했습니다.");
        } catch (error) {
            window.adminApi.showErrors(errors, error, labels);
            save.disabled = false;
        }
    });
})();
