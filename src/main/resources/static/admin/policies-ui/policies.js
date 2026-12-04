"use strict";

// The policies page: each document's form saves its text through PUT ../api/admin/policies/{id}, then updates the
// "last saved" line and shows the shared notice. The counter shows the text's length as it is typed.
const request = window.adminApi.client("../api/admin/policies");

for (const form of document.querySelectorAll(".policy-form")) {
    const id = form.dataset.policyId;
    const content = form.elements.content;
    const count = form.querySelector(".policy-count");
    const errors = document.querySelector(`#policy-${id}-errors`);
    const updated = document.querySelector(`#policy-${id}-updated`);
    const save = form.querySelector("button[type=submit]");

    const showCount = () => {
        count.textContent = content.value.length.toLocaleString("ko-KR");
    };
    content.addEventListener("input", showCount);
    showCount();

    form.addEventListener("submit", async event => {
        event.preventDefault();
        save.disabled = true;
        errors.replaceChildren();
        errors.hidden = true;
        try {
            const saved = await request(id, { method: "PUT", json: { content: content.value } });
            updated.textContent = saved.updatedAt ? `최종 수정 ${saved.updatedAt}` : "아직 등록되지 않음";
            window.adminNotice.show(`${saved.title}을 저장했습니다.`);
        } catch (error) {
            window.adminApi.showErrors(errors, error, { content: "본문" });
        } finally {
            save.disabled = false;
        }
    });
}
