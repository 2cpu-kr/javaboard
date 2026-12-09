"use strict";

// A board's write template and post notice (the 양식 button on admin/boards.html): read into #write-texts-dialog,
// saved together.
(() => {
    const request = window.adminApi.client("../api/admin/boards");
    window.adminDialogs.loaded({
        buttons: ".edit-write-texts",
        dialog: document.querySelector("#write-texts-dialog"),
        errors: document.querySelector("#write-texts-errors"),
        submit: document.querySelector("#write-texts-submit"),
        labels: { template: "글쓰기 양식", notice: "안내문", noticePosition: "안내문 위치" },
        load: id => request(`${id}/write-texts`),
        fill(fields, texts, name) {
            fields.templateEnabled.checked = texts.templateEnabled;
            fields.template.value = texts.template ?? "";
            fields.noticePosition.value = texts.noticePosition;
            fields.notice.value = texts.notice ?? "";
            document.querySelector("#write-texts-title").textContent = `${name} 양식·안내문`;
        },
        save: (id, fields) => request(`${id}/write-texts`, {
            method: "PUT",
            json: {
                template: fields.template.value,
                templateEnabled: fields.templateEnabled.checked,
                notice: fields.notice.value,
                noticePosition: fields.noticePosition.value,
            },
        }),
        doneMessage: name => `'${name}' 양식·안내문을 저장했습니다.`,
    });
})();
