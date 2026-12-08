"use strict";

// The DB partition page: a past month's partition is dropped after the confirm dialog (data-id is "table/yyyyMM").
const request = window.adminApi.client("../api/admin/partitions");

window.adminDialogs.confirmEach({
    buttons: ".drop-partition",
    dialog: document.querySelector("#drop-dialog"),
    name: document.querySelector("#drop-name"),
    nameKey: "name",
    errors: document.querySelector("#drop-errors"),
    confirm: document.querySelector("#drop-confirm"),
    action: id => request(id.split("/").map(encodeURIComponent).join("/"), { method: "DELETE" }),
    doneMessage: name => `파티션 ${name}을(를) 삭제했습니다.`
});
