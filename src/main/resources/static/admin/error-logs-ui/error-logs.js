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
