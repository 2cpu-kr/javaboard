"use strict";

const apiUrl = new URL("../api/admin/settings", window.location.href);
const form = document.querySelector("#setting-form");
const fields = form.elements;
const rows = document.querySelector("#settings");
const listStatus = document.querySelector("#list-status");
const saveStatus = document.querySelector("#save-status");
const errors = document.querySelector("#errors");
const loginHelp = document.querySelector("#login-help");
const reload = document.querySelector("#reload");
const newSetting = document.querySelector("#new-setting");
const save = document.querySelector("#save");
const textValue = document.querySelector("#text-value");
const booleanValue = document.querySelector("#boolean-value");
const booleanRadios = [...booleanValue.querySelectorAll("input[type=radio]")];
// Tailwind classes for the key, value, type and description cells.
const cellClasses = [
    "px-4 py-3 font-mono text-xs font-medium text-slate-900 break-all",
    "px-4 py-3 whitespace-pre-wrap break-all text-slate-700 min-w-[10rem]",
    "px-4 py-3",
    "px-4 py-3 text-slate-500 min-w-[8rem]"
];
const fieldLabels ={ settingKey: "설정 키", settingValue: "설정 값", valueType: "값 유형", description: "설명" };
let saving = false;
let ready = false;

function csrfToken() {
    const cookie = document.cookie.split(";").map(value => value.trim())
        .find(value => value.startsWith("XSRF-TOKEN="));
    return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : "";
}

async function requestSettings(options = {}) {
    const response = await fetch(apiUrl, {
        ...options,
        credentials: "same-origin",
        cache: "no-store",
        redirect: "error",
        headers: { Accept: "application/json, application/problem+json", ...options.headers }
    });
    if (!response.ok) {
        const problem = await response.json().catch(() => null);
        const error = new Error(typeof problem?.detail === "string" ? problem.detail : "요청을 처리하지 못했습니다.");
        error.status = response.status;
        error.fields = problem?.errors;
        throw error;
    }
    return response.json();
}

function showError(error, fallback) {
    const message = document.createElement("p");
    message.textContent = error.status ? error.message : fallback;
    errors.append(message);
    if (error.fields && typeof error.fields === "object") {
        const list = document.createElement("ul");
        list.className = "mt-1 list-disc space-y-0.5 pl-5";
        for (const [field, messages] of Object.entries(error.fields)) {
            if (!Array.isArray(messages)) {
                continue;
            }
            for (const text of messages) {
                const item = document.createElement("li");
                item.textContent = `${Object.hasOwn(fieldLabels, field) ? fieldLabels[field] : field}: ${text}`;
                list.append(item);
            }
        }
        if (list.childElementCount) {
            errors.append(list);
        }
    }
    if (error.status === 401) {
        ready = false;
        rows.replaceChildren();
        listStatus.textContent = "설정을 확인하려면 로그인하세요.";
        loginHelp.hidden = false;
    }
}

function renderSettings(settings) {
    rows.replaceChildren();
    for (const setting of settings) {
        const row = rows.insertRow();
        row.className = "align-top hover:bg-slate-50";
        const values = [setting.settingKey, setting.settingValue, setting.valueType, setting.description];
        values.forEach((value, index) => {
            const cell = row.insertCell();
            cell.className = cellClasses[index];
            cell.textContent = value ?? "—";
        });
        const button = document.createElement("button");
        button.type = "button";
        button.className = "rounded-md px-2.5 py-1 text-sm font-medium text-indigo-600 hover:bg-indigo-50 "
            + "focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500";
        button.textContent = "수정";
        button.setAttribute("aria-label", `${setting.settingKey} 수정`);
        button.addEventListener("click", () => {
            if (!saving) {
                editSetting(setting);
            }
        });
        const actions = row.insertCell();
        actions.className = "px-4 py-3 text-right";
        actions.append(button);
    }
}

function checkedBoolean() {
    return booleanRadios.find(radio => radio.checked)?.value ?? null;
}

// BOOLEAN values use the true/false radios; other types use the text area.
// Only the visible input is enabled, so the hidden one is left out of the submitted form data.
function showValueInput(isBoolean, value) {
    textValue.hidden = isBoolean;
    booleanValue.hidden = !isBoolean;
    fields.settingValue.disabled = isBoolean;
    const normalized = String(value ?? "").trim().toLowerCase();
    for (const radio of booleanRadios) {
        radio.disabled = !isBoolean;
        radio.required = isBoolean;
        radio.checked = isBoolean && radio.value === normalized;
    }
    if (!isBoolean) {
        fields.settingValue.value = value ?? "";
    }
}

function focusValueInput() {
    if (booleanValue.hidden) {
        fields.settingValue.focus();
    } else {
        (booleanRadios.find(radio => radio.checked) ?? booleanRadios[0]).focus();
    }
}

function editSetting(setting) {
    form.reset();
    fields.settingKey.readOnly = Boolean(setting);
    document.querySelector("#form-title").textContent = setting ? "설정 수정" : "설정 추가";
    if (setting) {
        fields.settingKey.value = setting.settingKey;
        fields.valueType.value = setting.valueType;
        fields.description.value = setting.description ?? "";
    }
    showValueInput(fields.valueType.value === "BOOLEAN", setting?.settingValue ?? "");
    errors.replaceChildren();
    saveStatus.hidden = true;
    if (setting) {
        focusValueInput();
    } else {
        fields.settingKey.focus();
    }
}

fields.valueType.addEventListener("change", () => {
    const isBoolean = fields.valueType.value === "BOOLEAN";
    if (isBoolean === !booleanValue.hidden) {
        return;
    }
    // Carry the current value over so switching types does not silently drop it.
    showValueInput(isBoolean, isBoolean ? fields.settingValue.value : checkedBoolean() ?? "");
});

async function loadSettings() {
    reload.disabled = true;
    save.disabled = true;
    listStatus.textContent = "설정 목록을 불러오는 중입니다.";
    try {
        const settings = await requestSettings();
        renderSettings(settings);
        listStatus.textContent = settings.length ? `${settings.length}개의 설정이 있습니다.` : "등록된 설정이 없습니다.";
        loginHelp.hidden = true;
        ready = true;
    } catch (error) {
        ready = false;
        rows.replaceChildren();
        listStatus.textContent = "설정 목록을 불러오지 못했습니다.";
        showError(error, "설정 목록을 불러오지 못했습니다. 연결 상태를 확인하고 새로고침하세요.");
    } finally {
        reload.disabled = false;
        save.disabled = saving || !ready;
    }
}

form.addEventListener("submit", async event => {
    event.preventDefault();
    if (saving || !ready || reload.disabled) {
        return;
    }
    errors.replaceChildren();
    saveStatus.hidden = true;
    const token = csrfToken();
    if (!token) {
        showError(new Error(), "보안 토큰을 찾을 수 없습니다. 설정 목록을 새로고침한 뒤 다시 시도하세요.");
        return;
    }

    const payload = Object.fromEntries(new FormData(form));
    if ("settingValueBoolean" in payload) {
        payload.settingValue = payload.settingValueBoolean;
        delete payload.settingValueBoolean;
    }
    saving = true;
    save.disabled = reload.disabled = newSetting.disabled = true;
    try {
        const saved = await requestSettings({
            method: "PUT",
            headers: { "Content-Type": "application/json", "X-XSRF-TOKEN": token },
            body: JSON.stringify(payload)
        });
        editSetting(saved);
        saveStatus.textContent = "설정을 저장했습니다.";
        saveStatus.hidden = false;
        await loadSettings();
    } catch (error) {
        showError(error, "저장 결과를 확인하지 못했습니다. 목록을 새로고침하여 저장 여부를 확인하세요.");
    } finally {
        saving = false;
        save.disabled = !ready;
        reload.disabled = newSetting.disabled = false;
    }
});

reload.addEventListener("click", () => {
    errors.replaceChildren();
    loadSettings();
});
newSetting.addEventListener("click", () => editSetting());
loadSettings();
