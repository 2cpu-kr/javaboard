"use strict";

// A board's notices (admin/board-notices.html): each switch (공지로 / 공지 해제, 비밀글로 / 비밀글 해제) saves its
// field (data-switch) as data-value and reloads with data-done.
(() => {
    const section = document.querySelector("#board-notices");
    if (!section) {
        return;
    }
    const request = window.adminApi.client(section.dataset.api);
    for (const button of section.querySelectorAll("[data-switch]")) {
        button.addEventListener("click", async () => {
            const field = button.dataset.switch;
            button.disabled = true;
            try {
                await request(`${button.dataset.id}/${field}`, { method: "PUT", json: { [field]: button.dataset.value === "true" } });
                window.adminNotice.reloadWith(button.dataset.done);
            } catch (error) {
                window.alert(error.status ? error.message : window.adminApi.connectionError);
                button.disabled = false;
            }
        });
    }
})();
