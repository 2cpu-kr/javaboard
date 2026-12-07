"use strict";

// The attendance admin screen: saves the settings form (PUT ../api/admin/attendance/settings) and deletes greetings
// (DELETE ../api/admin/attendance/{id}; the member keeps the points).
(() => {
    const request = window.adminApi.client("../api/admin/attendance");
    const form = document.querySelector("#attendance-settings");
    const errors = document.querySelector("#attendance-errors");
    const save = form.querySelector("button[type=submit]");
    const labels = {
        enabled: "사용", minPoints: "랜덤 포인트 최소", maxPoints: "랜덤 포인트 최대", greetingLength: "덕담 글자수",
        multiplier: "글자수 맞춤 배수", arrivalBonuses: "선착순 보너스", streakDays: "연속 출석 일수",
        streakBonus: "연속 출석 보너스", pageSize: "덕담 목록 수"
    };
    const numbers = ["minPoints", "maxPoints", "greetingLength", "multiplier", "streakDays", "streakBonus", "pageSize"];

    form.addEventListener("submit", async event => {
        event.preventDefault();
        save.disabled = true;
        errors.replaceChildren();
        errors.hidden = true;
        const json = { enabled: form.elements.enabled.checked, arrivalBonuses: form.elements.arrivalBonuses.value };
        for (const name of numbers) {
            json[name] = form.elements[name].value === "" ? -1 : Number(form.elements[name].value);
        }
        try {
            await request("settings", { method: "PUT", json });
            window.adminNotice.reloadWith("출석체크 설정을 저장했습니다.");
        } catch (error) {
            window.adminApi.showErrors(errors, error, labels);
            save.disabled = false;
        }
    });

    window.adminDialogs.confirmEach({
        buttons: ".delete-greeting",
        dialog: document.querySelector("#delete-dialog"),
        name: document.querySelector("#delete-name"),
        nameKey: "name",
        errors: document.querySelector("#delete-errors"),
        confirm: document.querySelector("#delete-confirm"),
        action: id => request(encodeURIComponent(id), { method: "DELETE" }),
        doneMessage: name => `${name}님의 덕담을 지웠습니다.`
    });
})();
