"use strict";

// A board's notices (admin/board-notices.html): each 공지로 / 공지 해제 button saves the post's notice and reloads.
(() => {
    const section = document.querySelector("#board-notices");
    if (!section) {
        return;
    }
    const request = window.adminApi.client(section.dataset.api);
    for (const button of section.querySelectorAll(".notice-toggle")) {
        button.addEventListener("click", async () => {
            const notice = button.dataset.notice === "true";
            button.disabled = true;
            try {
                await request(`${button.dataset.id}/notice`, { method: "PUT", json: { notice } });
                window.adminNotice.reloadWith(notice ? "공지로 정했습니다." : "공지를 해제했습니다.");
            } catch (error) {
                window.alert(error.status ? error.message : window.adminApi.connectionError);
                button.disabled = false;
            }
        });
    }
})();
