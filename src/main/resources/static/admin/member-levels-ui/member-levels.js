"use strict";

// The member levels page (templates/admin/member-levels.html): the highest level, and each level's name and icon.
const request = window.adminApi.client("../api/admin/member-levels");
const labels = { highest: "최고 레벨", name: "이름", iconFile: "아이콘", file: "아이콘" };
const highestForm = document.querySelector("#highest-form");
const highestErrors = document.querySelector("#highest-errors");
const highestSubmit = document.querySelector("#highest-submit");
const levelForm = document.querySelector("#level-form");
const levelErrors = document.querySelector("#level-errors");
const preview = document.querySelector("#icon-preview");
const remove = document.querySelector("#icon-remove");

highestForm.addEventListener("submit", async event => {
    event.preventDefault();
    const highest = Number(highestForm.elements.highest.value);
    highestSubmit.disabled = true;
    try {
        await request("highest", { method: "PUT", json: { highest } });
        window.adminNotice.reloadWith(`최고 레벨을 ${highest}(으)로 저장했습니다.`);
    } catch (error) {
        window.adminApi.showErrors(highestErrors, error, labels);
    } finally {
        highestSubmit.disabled = false;
    }
});

function showIcon(url) {
    preview.hidden = !url;
    remove.hidden = !url;
    if (url) {
        preview.src = url;
    } else {
        preview.removeAttribute("src");
    }
}

// Uploads a chosen icon at once; the level is saved with the name the server gives it.
levelForm.elements.iconUpload.addEventListener("change", async () => {
    const file = levelForm.elements.iconUpload.files[0];
    if (!file) {
        return;
    }
    const body = new FormData();
    body.append("file", file);
    try {
        const uploaded = await request("icons", { method: "POST", body });
        levelForm.elements.iconFile.value = uploaded.iconFile;
        showIcon(uploaded.url);
        levelErrors.hidden = true;
    } catch (error) {
        levelForm.elements.iconUpload.value = "";
        window.adminApi.showErrors(levelErrors, error, labels);
    }
});

remove.addEventListener("click", () => {
    levelForm.elements.iconFile.value = "";
    levelForm.elements.iconUpload.value = "";
    showIcon(null);
});

window.adminDialogs.editor({
    dialog: document.querySelector("#level-dialog"),
    title: document.querySelector("#level-title"),
    titles: { create: "레벨 수정", edit: "레벨 수정" },
    editButtons: ".edit-level",
    errors: levelErrors,
    submit: document.querySelector("#level-submit"),
    labels,
    fill(fields, data) {
        fields.name.value = data.name;
        fields.iconFile.value = data.iconFile ?? "";
        showIcon(data.iconUrl);
    },
    save(id, fields) {
        return request(encodeURIComponent(id), {
            method: "PUT",
            json: { name: fields.name.value, iconFile: fields.iconFile.value || null }
        });
    },
    doneMessage: (fields, adding, saved) => `레벨 ${saved.level} '${saved.name}'을(를) 저장했습니다.`
});
