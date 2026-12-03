"use strict";

const apiUrl = new URL("../api/admin/users", window.location.href);
const createDialog = document.querySelector("#create-dialog");
const createForm = document.querySelector("#create-form");
const createErrors = document.querySelector("#create-errors");
const createSubmit = document.querySelector("#create-submit");
const editDialog = document.querySelector("#edit-dialog");
const editForm = document.querySelector("#edit-form");
const editErrors = document.querySelector("#edit-errors");
const editSubmit = document.querySelector("#edit-submit");
const deleteDialog = document.querySelector("#delete-dialog");
const deleteErrors = document.querySelector("#delete-errors");
const deleteConfirm = document.querySelector("#delete-confirm");
const deleteUsername = document.querySelector("#delete-username");
const fieldLabels = { username: "아이디", email: "이메일", password: "비밀번호" };
let deleteTargetId = null;
let editTargetId = null;

function csrfToken() {
    const cookie = document.cookie.split(";").map(value => value.trim())
        .find(value => value.startsWith("XSRF-TOKEN="));
    return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : "";
}

async function requestUsers(path, options = {}) {
    const response = await fetch(path ? new URL(path, apiUrl.href + "/") : apiUrl, {
        ...options,
        credentials: "same-origin",
        cache: "no-store",
        redirect: "error",
        headers: {
            Accept: "application/json, application/problem+json",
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
            for (const text of Array.isArray(messages) ? messages : [messages]) {
                const item = document.createElement("li");
                item.textContent = `${fieldLabels[field] ?? field}: ${text}`;
                list.append(item);
            }
        }
        box.append(list);
    }
    box.hidden = false;
}

function reloadWith(message) {
    sessionStorage.setItem("admin-users-status", message);
    window.location.reload();
}

const pageStatus = document.querySelector("#page-status");
const saved = sessionStorage.getItem("admin-users-status");
if (saved) {
    sessionStorage.removeItem("admin-users-status");
    pageStatus.textContent = saved;
    pageStatus.hidden = false;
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
        await requestUsers("", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                username: fields.username.value,
                email: fields.email.value,
                password: fields.password.value
            })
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
        await requestUsers(encodeURIComponent(editTargetId), {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ email: fields.email.value, password: fields.password.value || null })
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

for (const button of document.querySelectorAll(".delete-user")) {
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
        await requestUsers(encodeURIComponent(deleteTargetId), { method: "DELETE" });
        reloadWith(`관리자 '${deleteUsername.textContent}' 계정을 삭제했습니다.`);
    } catch (error) {
        showErrors(deleteErrors, error);
    } finally {
        deleteConfirm.disabled = false;
    }
});
