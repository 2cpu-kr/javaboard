"use strict";

const apiUrl = new URL("../api/admin/member-groups", window.location.href);
const fieldLabels = { code: "코드", name: "이름", description: "설명", active: "활성" };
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
const deleteName = document.querySelector("#delete-name");
let editTargetId = null;
let deleteTargetId = null;

function csrfToken() {
    const cookie = document.cookie.split(";").map(value => value.trim())
        .find(value => value.startsWith("XSRF-TOKEN="));
    return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : "";
}

async function requestGroups(path, options = {}) {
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
        await requestGroups("", {
            method: "POST",
            body: JSON.stringify({ code: fields.code.value, name: fields.name.value, description: fields.description.value })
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
        await requestGroups(encodeURIComponent(editTargetId), {
            method: "PUT",
            body: JSON.stringify({ name: fields.name.value, description: fields.description.value, active: fields.active.checked })
        });
        reloadWith(`회원그룹 '${fields.name.value.trim()}'을(를) 수정했습니다.`);
    } catch (error) {
        showErrors(editErrors, error);
    } finally {
        editSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".delete-group")) {
    button.addEventListener("click", () => {
        if (button.disabled) {
            return;
        }
        deleteTargetId = button.dataset.id;
        deleteName.textContent = button.dataset.name;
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
        await requestGroups(encodeURIComponent(deleteTargetId), { method: "DELETE" });
        reloadWith(`회원그룹 '${deleteName.textContent}'을(를) 삭제했습니다.`);
    } catch (error) {
        showErrors(deleteErrors, error);
    } finally {
        deleteConfirm.disabled = false;
    }
});
