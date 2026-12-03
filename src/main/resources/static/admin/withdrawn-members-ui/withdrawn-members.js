"use strict";

const apiUrl = new URL("../api/admin/withdrawn-members", window.location.href);
const purgeDialog = document.querySelector("#purge-dialog");
const purgeErrors = document.querySelector("#purge-errors");
const purgeConfirm = document.querySelector("#purge-confirm");
const purgeUsername = document.querySelector("#purge-username");
let purgeTargetId = null;

function csrfToken() {
    const cookie = document.cookie.split(";").map(value => value.trim())
        .find(value => value.startsWith("XSRF-TOKEN="));
    return cookie ? decodeURIComponent(cookie.slice("XSRF-TOKEN=".length)) : "";
}

async function purge(id) {
    const response = await fetch(new URL(encodeURIComponent(id), apiUrl.href + "/"), {
        method: "DELETE",
        credentials: "same-origin",
        cache: "no-store",
        redirect: "error",
        headers: { Accept: "application/json, application/problem+json", "X-XSRF-TOKEN": csrfToken() }
    });
    if (!response.ok) {
        const problem = await response.json().catch(() => null);
        const error = new Error(typeof problem?.detail === "string" ? problem.detail : "요청을 처리하지 못했습니다.");
        error.status = response.status;
        throw error;
    }
}

for (const button of document.querySelectorAll("dialog [data-close]")) {
    button.addEventListener("click", () => button.closest("dialog").close());
}

for (const button of document.querySelectorAll(".purge-member")) {
    button.addEventListener("click", () => {
        purgeTargetId = button.dataset.id;
        purgeUsername.textContent = button.dataset.username;
        purgeErrors.hidden = true;
        purgeDialog.showModal();
    });
}

purgeConfirm.addEventListener("click", async () => {
    if (!purgeTargetId) {
        return;
    }
    purgeConfirm.disabled = true;
    try {
        await purge(purgeTargetId);
        window.adminNotice.reloadWith(`탈퇴 회원 '${purgeUsername.textContent}'을(를) 완전 삭제했습니다.`);
    } catch (error) {
        purgeErrors.textContent = error.status ? error.message : "서버에 연결하지 못했습니다. 로그인 상태를 확인해 주세요.";
        purgeErrors.hidden = false;
    } finally {
        purgeConfirm.disabled = false;
    }
});
