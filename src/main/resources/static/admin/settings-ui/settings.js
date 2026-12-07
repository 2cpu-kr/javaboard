"use strict";

// The settings screen (admin/site-settings.html): settings in groups, moved with ▲▼, edited and added in a dialog,
// deleted when an administrator added them. Groups are added, renamed, moved and deleted here too.
const request = window.adminApi.client("../api/admin/settings");
const settingDialog = document.querySelector("#setting-dialog");
const settingForm = document.querySelector("#setting-form");
const fields = settingForm.elements;
const settingErrors = document.querySelector("#setting-errors");
const settingSubmit = document.querySelector("#setting-submit");
const textValue = document.querySelector("#text-value");
const booleanValue = document.querySelector("#boolean-value");
const booleanRadios = [...booleanValue.querySelectorAll("input[type=radio]")];
const systemDescription = document.querySelector("#system-description");
const groupDialog = document.querySelector("#group-dialog");
const groupForm = document.querySelector("#group-form");
const groupErrors = document.querySelector("#group-errors");
const groupSubmit = document.querySelector("#group-submit");
const fieldLabels = { settingKey: "설정 키", settingValue: "값", valueType: "값 유형", description: "설명", groupId: "그룹", name: "그룹 이름" };
let editing = null;
let editingGroup = "";
let renaming = null;

function reloadWith(message) {
    window.adminNotice.reloadWith(message);
}

function alertError(error) {
    window.alert(error.status ? error.message : window.adminApi.connectionError);
}

function checkedBoolean() {
    return booleanRadios.find(radio => radio.checked)?.value ?? null;
}

// BOOLEAN values use the true/false radios, other types the text area; only the visible input is enabled.
function showValueInput(isBoolean, value) {
    textValue.hidden = isBoolean;
    booleanValue.hidden = !isBoolean;
    fields.settingValue.disabled = isBoolean;
    const normalized = String(value ?? "").trim().toLowerCase();
    for (const radio of booleanRadios) {
        radio.disabled = !isBoolean;
        radio.checked = isBoolean && radio.value === normalized;
    }
    if (!isBoolean) {
        fields.settingValue.value = value ?? "";
    }
}

// System settings show their value only; added ones also their type and description.
function openSetting(setting, groupId) {
    editing = setting;
    editingGroup = groupId ?? "";
    settingForm.reset();
    settingErrors.hidden = true;
    const system = Boolean(setting?.system);
    document.querySelector("#setting-title").textContent = setting ? "설정 수정" : "설정 추가";
    fields.settingKey.readOnly = Boolean(setting);
    fields.settingKey.value = setting?.settingKey ?? "";
    fields.groupId.value = groupId ?? "";
    fields.valueType.value = setting?.valueType ?? "STRING";
    fields.description.value = setting?.description ?? "";
    for (const element of settingForm.querySelectorAll(".custom-only")) {
        element.hidden = system;
    }
    systemDescription.hidden = !system;
    systemDescription.textContent = system ? setting.description ?? "" : "";
    showValueInput(fields.valueType.value === "BOOLEAN", setting?.settingValue ?? "");
    settingDialog.showModal();
}

fields.valueType.addEventListener("change", () => {
    const isBoolean = fields.valueType.value === "BOOLEAN";
    if (isBoolean !== booleanValue.hidden) {
        return;
    }
    // Carry the current value over so switching types does not silently drop it.
    showValueInput(isBoolean, isBoolean ? fields.settingValue.value : checkedBoolean() ?? "");
});

document.querySelector("#new-setting").addEventListener("click", () => openSetting(null, ""));

for (const button of document.querySelectorAll(".edit-setting")) {
    button.addEventListener("click", async () => {
        const row = button.closest(".setting-row");
        try {
            const setting = (await request()).find(candidate => candidate.settingKey === row.dataset.key);
            if (!setting) {
                reloadWith(`설정 '${row.dataset.key}'을(를) 찾을 수 없습니다.`);
                return;
            }
            openSetting(setting, button.closest(".setting-group").dataset.groupId);
        } catch (error) {
            alertError(error);
        }
    });
}

settingForm.addEventListener("submit", async event => {
    event.preventDefault();
    const key = fields.settingKey.value.trim().toLowerCase();
    const value = booleanValue.hidden ? fields.settingValue.value : checkedBoolean();
    const groupId = fields.groupId.value ? Number(fields.groupId.value) : null;
    settingSubmit.disabled = true;
    try {
        await request("", {
            method: "PUT",
            json: {
                settingKey: key, settingValue: value, valueType: fields.valueType.value,
                description: fields.description.value, groupId
            }
        });
        // The group of an existing setting changes through its own request (a new one is placed by the save).
        if (editing && String(groupId ?? "") !== editingGroup) {
            await request(`${encodeURIComponent(key)}/place`, { method: "PATCH", json: { groupId } });
        }
        reloadWith(`설정 '${key}'을(를) 저장했습니다.`);
    } catch (error) {
        window.adminApi.showErrors(settingErrors, error, fieldLabels);
    } finally {
        settingSubmit.disabled = false;
    }
});

for (const button of document.querySelectorAll(".move-setting")) {
    button.addEventListener("click", async () => {
        const key = button.closest(".setting-row").dataset.key;
        try {
            await request(`${encodeURIComponent(key)}/place`, { method: "PATCH", json: { direction: button.dataset.direction } });
            window.location.reload();
        } catch (error) {
            alertError(error);
        }
    });
}

for (const button of document.querySelectorAll(".delete-setting")) {
    button.addEventListener("click", async () => {
        const key = button.closest(".setting-row").dataset.key;
        if (!window.confirm(`설정 '${key}'을(를) 삭제할까요?`)) {
            return;
        }
        try {
            await request(encodeURIComponent(key), { method: "DELETE" });
            reloadWith(`설정 '${key}'을(를) 삭제했습니다.`);
        } catch (error) {
            alertError(error);
        }
    });
}

function openGroup(group) {
    renaming = group;
    groupForm.reset();
    groupErrors.hidden = true;
    document.querySelector("#group-title").textContent = group ? "그룹 이름 변경" : "그룹 추가";
    groupForm.elements.name.value = group?.name ?? "";
    groupDialog.showModal();
}

document.querySelector("#new-group").addEventListener("click", () => openGroup(null));

groupForm.addEventListener("submit", async event => {
    event.preventDefault();
    const name = groupForm.elements.name.value.trim();
    groupSubmit.disabled = true;
    try {
        if (renaming) {
            await request(`groups/${renaming.id}`, { method: "PATCH", json: { name } });
            reloadWith(`그룹 '${name}'(으)로 이름을 바꿨습니다.`);
        } else {
            await request("groups", { method: "POST", json: { name } });
            reloadWith(`그룹 '${name}'을(를) 추가했습니다.`);
        }
    } catch (error) {
        window.adminApi.showErrors(groupErrors, error, fieldLabels);
    } finally {
        groupSubmit.disabled = false;
    }
});

function groupOf(button) {
    const section = button.closest(".setting-group");
    return { id: section.dataset.groupId, name: section.dataset.groupName };
}

for (const button of document.querySelectorAll(".rename-group")) {
    button.addEventListener("click", () => openGroup(groupOf(button)));
}

for (const button of document.querySelectorAll(".move-group")) {
    button.addEventListener("click", async () => {
        try {
            await request(`groups/${groupOf(button).id}`, { method: "PATCH", json: { direction: button.dataset.direction } });
            window.location.reload();
        } catch (error) {
            alertError(error);
        }
    });
}

for (const button of document.querySelectorAll(".delete-group")) {
    button.addEventListener("click", async () => {
        const group = groupOf(button);
        if (!window.confirm(`그룹 '${group.name}'을(를) 삭제할까요? 그룹의 설정은 미분류로 옮겨집니다.`)) {
            return;
        }
        try {
            await request(`groups/${group.id}`, { method: "DELETE" });
            reloadWith(`그룹 '${group.name}'을(를) 삭제했습니다.`);
        } catch (error) {
            alertError(error);
        }
    });
}
