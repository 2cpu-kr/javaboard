"use strict";

const request = window.adminApi.client("../api/admin/withdrawn-members");

window.adminDialogs.confirmEach({
    buttons: ".purge-member",
    dialog: document.querySelector("#purge-dialog"),
    name: document.querySelector("#purge-username"),
    nameKey: "username",
    errors: document.querySelector("#purge-errors"),
    confirm: document.querySelector("#purge-confirm"),
    action: id => request(encodeURIComponent(id), { method: "DELETE" }),
    doneMessage: username => `탈퇴 회원 '${username}'을(를) 완전 삭제했습니다.`
});
