"use strict";

const request = window.adminApi.client("../api/admin/member-groups");
const fieldLabels = { code: "코드", name: "이름", description: "설명", active: "활성" };
const createDialog = document.querySelector("#create-dialog");
const createForm = document.querySelector("#create-form");
const createErrors = document.querySelector("#create-errors");
const createSubmit = document.querySelector("#create-submit");
const editDialog = document.querySelector("#edit-dialog");
const editForm = document.querySelector("#edit-form");
const editErrors = document.querySelector("#edit-errors");
const editSubmit = document.querySelector("#edit-submit");
let editTargetId = null;

function showErrors(box, error) {
    window.adminApi.showErrors(box, error, fieldLabels);
}

function reloadWith(message) {
    window.adminNotice.reloadWith(message);
}

document.querySelector("#open-create").addEventListener("click", () => {
    createForm.reset();
    createErrors.hidden = true;
    createDialog.showModal();
});

createForm.addEventListener("submit", async event => {
    event.preventDefault();
    const fields = createForm.elements;
    createSubmit.disabled = true;
    try {
        await request("", {
            method: "POST",
            json: { code: fields.code.value, name: fields.name.value, description: fields.description.value }
        });
        reloadWith(`회원그룹 '${fields.name.value.trim()}'을(를) 등록했습니다.`);
    } catch (error) {
        showErrors(createErrors, error);
    } finally {
        createSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".edit-group")) {
    button.addEventListener("click", () => {
        editTargetId = button.dataset.id;
        const fields = editForm.elements;
        fields.code.value = button.dataset.code;
        fields.name.value = button.dataset.name;
        fields.description.value = button.dataset.description ?? "";
        fields.active.checked = button.dataset.active === "true";
        editErrors.hidden = true;
        editDialog.showModal();
        fields.name.focus();
    });
}

editForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!editTargetId) {
        return;
    }
    const fields = editForm.elements;
    editSubmit.disabled = true;
    try {
        await request(encodeURIComponent(editTargetId), {
            method: "PUT",
            json: { name: fields.name.value, description: fields.description.value, active: fields.active.checked }
        });
        reloadWith(`회원그룹 '${fields.name.value.trim()}'을(를) 수정했습니다.`);
    } catch (error) {
        showErrors(editErrors, error);
    } finally {
        editSubmit.disabled = false;
    }
});

window.adminDialogs.confirmEach({
    buttons: ".delete-group",
    dialog: document.querySelector("#delete-dialog"),
    name: document.querySelector("#delete-name"),
    nameKey: "name",
    errors: document.querySelector("#delete-errors"),
    confirm: document.querySelector("#delete-confirm"),
    action: id => request(encodeURIComponent(id), { method: "DELETE" }),
    doneMessage: name => `회원그룹 '${name}'을(를) 삭제했습니다.`
});
