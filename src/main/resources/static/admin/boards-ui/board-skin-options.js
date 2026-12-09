"use strict";

// A board's skin settings (the 스킨 설정 button on admin/boards.html, for skins that declare settings): read, one
// number box per setting in #skin-options-dialog, saved.
(() => {
    const request = window.adminApi.client("../api/admin/boards");
    const dialog = document.querySelector("#skin-options-dialog");
    const form = document.querySelector("#skin-options-form");
    const fields = document.querySelector("#skin-options-fields");
    const template = document.querySelector("#skin-option-template");
    const errors = document.querySelector("#skin-options-errors");
    const submit = document.querySelector("#skin-options-submit");
    let boardId = null;
    let boardName = "";
    let labels = {};

    function show(view) {
        fields.replaceChildren();
        labels = {};
        for (const option of view.options) {
            const item = template.content.cloneNode(true);
            item.querySelector(".skin-option-label").textContent = option.label;
            const input = item.querySelector("input");
            input.name = option.name;
            input.min = option.min;
            input.max = option.max;
            input.value = option.value;
            labels[option.name] = option.label;
            fields.append(item);
        }
        document.querySelector("#skin-options-title").textContent = `${boardName} ${view.skinLabel} 스킨 설정`;
    }

    for (const button of document.querySelectorAll(".edit-skin-options")) {
        button.addEventListener("click", async () => {
            boardId = button.dataset.id;
            boardName = button.dataset.name;
            errors.hidden = true;
            try {
                show(await request(`${boardId}/skin-options`));
                dialog.showModal();
            } catch (error) {
                window.alert(error.status ? error.message : window.adminApi.connectionError);
            }
        });
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const values = {};
        for (const input of fields.querySelectorAll("input")) {
            values[input.name] = input.value === "" ? null : Number(input.value);
        }
        submit.disabled = true;
        try {
            await request(`${boardId}/skin-options`, { method: "PUT", json: { values } });
            dialog.close();
            window.adminNotice.show(`'${boardName}' 스킨 설정을 저장했습니다.`);
        } catch (error) {
            window.adminApi.showErrors(errors, error, labels);
        } finally {
            submit.disabled = false;
        }
    });
})();
