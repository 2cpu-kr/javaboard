"use strict";

const apiUrl = new URL("../api/admin/members", window.location.href);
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

function csrfToken() {
    const cookie = document.cookie.split(";").map(value => value.trim())
        .find(value => value.startsWith("XSRF-TOKEN="));
    return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : "";
}

async function requestMembers(path, options = {}) {
    const response = await fetch(path ? new URL(path, apiUrl.href + "/") : apiUrl, {
        ...options,
        credentials: "same-origin",
        cache: "no-store",
        redirect: "error",
        headers: {
            Accept: "application/json, application/problem+json",
            "Content-Type": "application/json",
            "X-XSRF-TOKEN": csrfToken(),
            ...options.headers
        }
    });
    if (!response.ok) {
        const problem = await response.json().catch(() => null);
        const error = new Error(typeof problem?.detail === "string" ? problem.detail : "요청을 처리하지 못했습니다.");
        error.status = response.status;
        error.fields = problem?.errors;
        throw error;
    }
}

function showErrors(box, error) {
    box.replaceChildren();
    const message = document.createElement("p");
    message.textContent = error.status ? error.message : "서버에 연결하지 못했습니다. 로그인 상태를 확인해 주세요.";
    box.append(message);
    if (error.fields && typeof error.fields === "object") {
        const list = document.createElement("ul");
        list.className = "mt-1 list-disc space-y-0.5 pl-5";
        for (const [field, messages] of Object.entries(error.fields)) {
            const name = field.replace(/\[\d+]$/, "");
            for (const text of Array.isArray(messages) ? messages : [messages]) {
                const item = document.createElement("li");
                item.textContent = `${fieldLabels[name] ?? field}: ${text}`;
                list.append(item);
            }
        }
        box.append(list);
    }
    box.hidden = false;
}

function checkedGroups(form) {
    return [...form.querySelectorAll("input[name=groupCodes]:checked")].map(input => input.value);
}

function reloadWith(message) {
    window.adminNotice.reloadWith(message);
}

for (const button of document.querySelectorAll("dialog [data-close]")) {
    button.addEventListener("click", () => button.closest("dialog").close());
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
        await requestMembers("", {
            method: "POST",
            body: JSON.stringify({
                username: fields.username.value,
                nickname: fields.nickname.value,
                email: fields.email.value,
                password: fields.password.value,
                groupCodes: checkedGroups(createForm)
            })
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
        await requestMembers(`${encodeURIComponent(groupsTargetId)}/groups`, {
            method: "PATCH",
            body: JSON.stringify({ groupCodes })
        });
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
            await requestMembers(`${encodeURIComponent(button.dataset.id)}/status`, {
                method: "PATCH",
                body: JSON.stringify({ status: next })
            });
            reloadWith(`회원 '${button.dataset.username}'을(를) ${label}했습니다.`);
        } catch (error) {
            button.disabled = false;
            window.alert(error.status ? error.message : "서버에 연결하지 못했습니다. 로그인 상태를 확인해 주세요.");
        }
    });
}

const deleteDialog = document.querySelector("#delete-dialog");
const deleteErrors = document.querySelector("#delete-errors");
const deleteConfirm = document.querySelector("#delete-confirm");
const deleteUsername = document.querySelector("#delete-username");
let deleteTargetId = null;

for (const button of document.querySelectorAll(".delete-member")) {
    button.addEventListener("click", () => {
        if (button.disabled) {
            return;
        }
        deleteTargetId = button.dataset.id;
        deleteUsername.textContent = button.dataset.username;
        deleteErrors.hidden = true;
        deleteDialog.showModal();
    });
}

deleteConfirm.addEventListener("click", async () => {
    if (!deleteTargetId) {
        return;
    }
    deleteConfirm.disabled = true;
    try {
        await requestMembers(encodeURIComponent(deleteTargetId), { method: "DELETE" });
        reloadWith(`회원 '${deleteUsername.textContent}'을(를) 삭제했습니다. 탈퇴 회원 메뉴에서 확인할 수 있습니다.`);
    } catch (error) {
        showErrors(deleteErrors, error);
    } finally {
        deleteConfirm.disabled = false;
    }
});
