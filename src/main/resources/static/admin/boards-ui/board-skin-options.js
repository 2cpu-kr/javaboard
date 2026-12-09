"use strict";

// A board's skin settings (the 스킨 설정 button on admin/boards.html, for skins that declare settings): read, one
// number box per setting in #skin-options-dialog, saved.
(() => {
    const request = window.adminApi.client("../api/admin/boards");
    const fieldList = document.querySelector("#skin-options-fields");
    const template = document.querySelector("#skin-option-template");
    const labels = {};
    window.adminDialogs.loaded({
        buttons: ".edit-skin-options",
        dialog: document.querySelector("#skin-options-dialog"),
        errors: document.querySelector("#skin-options-errors"),
        submit: document.querySelector("#skin-options-submit"),
        labels,
        load: id => request(`${id}/skin-options`),
        fill(fields, view, name) {
            fieldList.replaceChildren();
            for (const option of view.options) {
                const item = template.content.cloneNode(true);
                item.querySelector(".skin-option-label").textContent = option.label;
                const input = item.querySelector("input");
                input.name = option.name;
                input.min = option.min;
                input.max = option.max;
                input.value = option.value;
                labels[option.name] = option.label;
                fieldList.append(item);
            }
            document.querySelector("#skin-options-title").textContent = `${name} ${view.skinLabel} 스킨 설정`;
        },
        save(id) {
            const values = {};
            for (const input of fieldList.querySelectorAll("input")) {
                values[input.name] = input.value === "" ? null : Number(input.value);
            }
            return request(`${id}/skin-options`, { method: "PUT", json: { values } });
        },
        doneMessage: name => `'${name}' 스킨 설정을 저장했습니다.`,
    });
})();
