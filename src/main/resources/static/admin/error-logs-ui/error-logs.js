"use strict";

// "차단" on an address that asked for addresses without a page: adds an IP block for that one address.
const dialog = document.querySelector("#block-dialog");
if (dialog) {
    const request = window.adminApi.client("../api/admin/ip-blocks");
    window.adminDialogs.confirmEach({
        buttons: ".block-address",
        dialog,
        name: document.querySelector("#block-name"),
        nameKey: "id",
        errors: document.querySelector("#block-errors"),
        confirm: document.querySelector("#block-confirm"),
        action: address => request("", { method: "POST", json: { address, reason: "없는 주소(404) 반복", expiresOn: null } }),
        doneMessage: address => `${address}을 차단했습니다.`
    });
}

// The list leaves stack traces out (they are often several KB each): one is read when its row is first opened.
const stackTraces = window.adminApi.client("../api/admin/error-logs");
document.querySelectorAll(".error-stack-details").forEach(details => {
    let loaded = false;
    details.addEventListener("toggle", async () => {
        if (!details.open || loaded) {
            return;
        }
        loaded = true;
        const pre = details.querySelector(".error-stack");
        try {
            const body = await stackTraces(`${details.dataset.id}/stack-trace`);
            pre.textContent = body.stackTrace || "보관된 스택 트레이스가 없습니다.";
        } catch (error) {
            loaded = false;
            pre.textContent = "스택 트레이스를 불러오지 못했습니다. 다시 펼쳐 보세요.";
        }
    });
});
