"use strict";

const request = window.adminApi.client("../api/admin/boards");

window.adminDialogs.editor({
    dialog: document.querySelector("#board-dialog"),
    title: document.querySelector("#board-title"),
    titles: { create: "게시판 만들기", edit: "게시판 수정" },
    createButton: "#open-create",
    editButtons: ".edit-board",
    errors: document.querySelector("#board-errors"),
    submit: document.querySelector("#board-submit"),
    labels: {
        groupId: "게시판 그룹", code: "코드", name: "이름", description: "설명", pageRows: "목록 글 수",
        deletedCommentDisplay: "삭제된 댓글 표시", sortOrder: "정렬 순서", active: "활성",
        useRecommend: "추천 사용", useDisrecommend: "비추천 사용", showVotesInList: "글 목록에 추천 수 표시", useReport: "신고 사용", usePoll: "투표 사용"
    },
    readonlyWhenEditing: ["code"],
    fill(fields, data) {
        if (data) {
            fields.groupId.value = data.groupId;
            fields.code.value = data.code;
            fields.name.value = data.name;
            fields.description.value = data.description ?? "";
            fields.pageRows.value = data.pageRows;
            fields.deletedCommentDisplay.value = data.commentDisplay;
            fields.sortOrder.value = data.sortOrder;
            fields.active.checked = data.active === "true";
            fields.useRecommend.checked = data.useRecommend === "true";
            fields.useDisrecommend.checked = data.useDisrecommend === "true";
            fields.showVotesInList.checked = data.showVotesInList === "true";
            fields.useReport.checked = data.useReport === "true";
            fields.usePoll.checked = data.usePoll === "true";
        }
    },
    save: (id, fields) => request(id ? encodeURIComponent(id) : "", {
        method: id ? "PUT" : "POST",
        json: {
            groupId: fields.groupId.value, code: fields.code.value, name: fields.name.value,
            description: fields.description.value, pageRows: fields.pageRows.value,
            deletedCommentDisplay: fields.deletedCommentDisplay.value, sortOrder: fields.sortOrder.value,
            active: fields.active.checked, useRecommend: fields.useRecommend.checked,
            useDisrecommend: fields.useDisrecommend.checked, showVotesInList: fields.showVotesInList.checked,
            useReport: fields.useReport.checked, usePoll: fields.usePoll.checked
        }
    }),
    doneMessage: (fields, adding) => `게시판 '${fields.name.value.trim()}'을(를) ${adding ? "만들었" : "수정했"}습니다.`
});

window.adminDialogs.confirmEach({
    buttons: ".delete-board",
    dialog: document.querySelector("#delete-dialog"),
    name: document.querySelector("#delete-name"),
    nameKey: "name",
    errors: document.querySelector("#delete-errors"),
    confirm: document.querySelector("#delete-confirm"),
    action: id => request(encodeURIComponent(id), { method: "DELETE" }),
    doneMessage: name => `게시판 '${name}'을(를) 삭제했습니다.`
});

window.adminAcl.attach(".edit-acl");
