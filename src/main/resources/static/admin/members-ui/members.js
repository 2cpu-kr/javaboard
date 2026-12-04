"use strict";

const request = window.adminApi.client("../api/admin/members");
const createDialog = document.querySelector("#create-dialog");
const createForm = document.querySelector("#create-form");
const createErrors = document.querySelector("#create-errors");
const createSubmit = document.querySelector("#create-submit");
const groupsDialog = document.querySelector("#groups-dialog");
const groupsForm = document.querySelector("#groups-form");
const groupsErrors = document.querySelector("#groups-errors");
const groupsSubmit = document.querySelector("#groups-submit");
const groupsUsername = document.querySelector("#groups-username");
const fieldLabels = { username: "아이디", nickname: "닉네임", email: "이메일", password: "비밀번호", groupCodes: "회원그룹", status: "상태" };
let groupsTargetId = null;

function showErrors(box, error) {
    window.adminApi.showErrors(box, error, fieldLabels);
}

function checkedGroups(form) {
    return [...form.querySelectorAll("input[name=groupCodes]:checked")].map(input => input.value);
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
            json: {
                username: fields.username.value,
                nickname: fields.nickname.value,
                email: fields.email.value,
                password: fields.password.value,
                groupCodes: checkedGroups(createForm)
            }
        });
        fields.password.value = "";
        reloadWith(`회원 '${fields.username.value.trim().toLowerCase()}'을(를) 등록했습니다.`);
    } catch (error) {
        showErrors(createErrors, error);
    } finally {
        createSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".edit-groups")) {
    button.addEventListener("click", () => {
        if (button.disabled) {
            return;
        }
        groupsTargetId = button.dataset.id;
        groupsUsername.textContent = button.dataset.username;
        const current = (button.dataset.groups ?? "").split(",").filter(Boolean);
        for (const input of groupsForm.querySelectorAll("input[name=groupCodes]")) {
            input.checked = current.includes(input.value);
        }
        groupsErrors.hidden = true;
        groupsDialog.showModal();
    });
}

groupsForm.addEventListener("submit", async event => {
    event.preventDefault();
    if (!groupsTargetId) {
        return;
    }
    const groupCodes = checkedGroups(groupsForm);
    groupsSubmit.disabled = true;
    try {
        await request(`${encodeURIComponent(groupsTargetId)}/groups`, { method: "PATCH", json: { groupCodes } });
        reloadWith(`회원 '${groupsUsername.textContent}'의 회원그룹을 변경했습니다.`);
    } catch (error) {
        showErrors(groupsErrors, error);
    } finally {
        groupsSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".toggle-status")) {
    button.addEventListener("click", async () => {
        if (button.disabled) {
            return;
        }
        const next = button.dataset.next;
        const label = next === "BLOCKED" ? "차단" : "차단 해제";
        if (!window.confirm(`회원 '${button.dataset.username}'을(를) ${label}할까요?`)) {
            return;
        }
        button.disabled = true;
        try {
            await request(`${encodeURIComponent(button.dataset.id)}/status`, { method: "PATCH", json: { status: next } });
            reloadWith(`회원 '${button.dataset.username}'을(를) ${label}했습니다.`);
        } catch (error) {
            button.disabled = false;
            window.alert(error.status ? error.message : window.adminApi.connectionError);
        }
    });
}

window.adminDialogs.confirmEach({
    buttons: ".delete-member",
    dialog: document.querySelector("#delete-dialog"),
    name: document.querySelector("#delete-username"),
    nameKey: "username",
    errors: document.querySelector("#delete-errors"),
    confirm: document.querySelector("#delete-confirm"),
    action: id => request(encodeURIComponent(id), { method: "DELETE" }),
    doneMessage: username => `회원 '${username}'을(를) 삭제했습니다. 탈퇴 회원 메뉴에서 확인할 수 있습니다.`
});
