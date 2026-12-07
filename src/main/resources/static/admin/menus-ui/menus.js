"use strict";

// The admin menu screen (admin/menus.html): groups and ▲▼ are common-ui/groups.js; a menu's group select moves it last
// into the chosen group.
const request = window.adminApi.client("../api/admin/menus");

window.adminGroups.attach(request, "미분류");

for (const select of document.querySelectorAll(".menu-group")) {
    const row = select.closest(".menu-row");
    select.addEventListener("change", async () => {
        const groupId = select.value ? Number(select.value) : null;
        try {
            await window.adminGroups.place(request, row.dataset.key, { groupId });
            const group = select.options[select.selectedIndex].text;
            window.adminNotice.reloadWith(`메뉴 '${row.dataset.label}'을(를) '${group}'(으)로 옮겼습니다.`);
        } catch (error) {
            window.adminGroups.alertError(error);
        }
    });
}
