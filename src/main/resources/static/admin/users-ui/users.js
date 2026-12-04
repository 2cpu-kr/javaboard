"use strict";

const request = window.adminApi.client("../api/admin/users");
const createDialog = document.querySelector("#create-dialog");
const createForm = document.querySelector("#create-form");
const createErrors = document.querySelector("#create-errors");
const createSubmit = document.querySelector("#create-submit");
const editDialog = document.querySelector("#edit-dialog");
const editForm = document.querySelector("#edit-form");
const editErrors = document.querySelector("#edit-errors");
const editSubmit = document.querySelector("#edit-submit");
const fieldLabels = { username: "아이디", email: "이메일", password: "비밀번호" };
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
            json: { username: fields.username.value, email: fields.email.value, password: fields.password.value }
        });
        fields.password.value = "";
        reloadWith(`관리자 '${fields.username.value.trim().toLowerCase()}' 계정을 추가했습니다.`);
    } catch (error) {
        showErrors(createErrors, error);
    } finally {
        createSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".edit-user")) {
    button.addEventListener("click", () => {
        if (button.disabled) {
            return;
        }
        editTargetId = button.dataset.id;
        editForm.reset();
        editForm.elements.username.value = button.dataset.username;
        editForm.elements.email.value = button.dataset.email ?? "";
        editErrors.hidden = true;
        editDialog.showModal();
        editForm.elements.email.focus();
    });
}

editForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!editTargetId) {
        return;
    }
    const fields = editForm.elements;
    if (fields.password.value !== fields.passwordConfirm.value) {
        showErrors(editErrors, { status: 400, message: "새 비밀번호와 확인 값이 일치하지 않습니다." });
        return;
    }
    editSubmit.disabled = true;
    try {
        await request(encodeURIComponent(editTargetId), {
            method: "PUT",
            json: { email: fields.email.value, password: fields.password.value || null }
        });
        fields.password.value = "";
        fields.passwordConfirm.value = "";
        reloadWith(`관리자 '${fields.username.value}' 계정 정보를 수정했습니다.`);
    } catch (error) {
        showErrors(editErrors, error);
    } finally {
        editSubmit.disabled = false;
    }
});

window.adminDialogs.confirmEach({
    buttons: ".delete-user",
    dialog: document.querySelector("#delete-dialog"),
    name: document.querySelector("#delete-username"),
    nameKey: "username",
    errors: document.querySelector("#delete-errors"),
    confirm: document.querySelector("#delete-confirm"),
    action: id => request(encodeURIComponent(id), { method: "DELETE" }),
    doneMessage: username => `관리자 '${username}' 계정을 삭제했습니다.`
});
