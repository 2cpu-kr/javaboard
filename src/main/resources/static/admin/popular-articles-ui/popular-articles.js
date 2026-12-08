"use strict";

const request = window.adminApi.client("../api/admin/popular-articles");

for (const [action, method, message] of [["block", "PUT", "인기글에서 뺐습니다"], ["unblock", "DELETE", "인기글로 돌려놓았습니다"]]) {
    window.adminDialogs.confirmEach({
        buttons: `.${action}-popular`,
        dialog: document.querySelector(`#${action}-dialog`),
        name: document.querySelector(`#${action}-name`),
        nameKey: "title",
        errors: document.querySelector(`#${action}-errors`),
        confirm: document.querySelector(`#${action}-confirm`),
        action: id => request(`${encodeURIComponent(id)}/block`, { method }),
        doneMessage: title => `'${title}' 글을 ${message}.`
    });
}
