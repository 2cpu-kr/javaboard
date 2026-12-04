"use strict";

// The hamburger button of the site header shows or hides the account menu on small screens (signed-in only).
const menuToggle = document.querySelector("#menu-toggle");
const mobileMenu = document.querySelector("#mobile-menu");

if (menuToggle && mobileMenu) {
    menuToggle.addEventListener("click", () => {
        const open = mobileMenu.hidden;
        mobileMenu.hidden = !open;
        menuToggle.setAttribute("aria-expanded", String(open));
        menuToggle.setAttribute("aria-label", open ? "메뉴 닫기" : "메뉴 열기");
    });
}
