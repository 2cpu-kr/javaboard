"use strict";

// A board's points (the 포인트 button on admin/boards.html): read, edited in #points-dialog and saved.
(() => {
    const request = window.adminApi.client("../api/admin/boards");
    const dialog = document.querySelector("#points-dialog");
    const form = document.querySelector("#points-form");
    const errors = document.querySelector("#points-errors");
    const submit = document.querySelector("#points-submit");
    const numbers = ["write", "read", "comment", "articleDelete", "commentDelete"];
    const labels = { enabled: "포인트 사용", write: "글쓰기", read: "글 읽기", comment: "댓글 쓰기",
        articleDelete: "글 삭제", commentDelete: "댓글 삭제" };
    let boardId = null;
    let boardName = "";

    for (const button of document.querySelectorAll(".edit-points")) {
        button.addEventListener("click", async () => {
            boardId = button.dataset.id;
            boardName = button.dataset.name;
            errors.hidden = true;
            try {
                const rules = await request(`${boardId}/points`);
                form.elements.enabled.checked = rules.enabled;
                for (const name of numbers) {
                    form.elements[name].value = rules[name];
                }
                document.querySelector("#points-title").textContent = `${boardName} 포인트`;
                dialog.showModal();
            } catch (error) {
                window.alert(error.status ? error.message : window.adminApi.connectionError);
            }
        });
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();
        const json = { enabled: form.elements.enabled.checked };
        for (const name of numbers) {
            json[name] = Number(form.elements[name].value);
        }
        submit.disabled = true;
        try {
            await request(`${boardId}/points`, { method: "PUT", json });
            dialog.close();
            window.adminNotice.show(`'${boardName}' 포인트를 저장했습니다.`);
        } catch (error) {
            window.adminApi.showErrors(errors, error, labels);
        } finally {
            submit.disabled = false;
        }
    });
})();
