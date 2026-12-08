"use strict";

// One notice slot in the header for every admin page.
// adminNotice.show(message) displays it now; adminNotice.reloadWith(message) shows it after a reload, and
// adminNotice.goWith(url, message) on the page it goes to.
(() => {
    const storageKey = "admin-notice";
    const hideAfterMs = 8000;
    const box = document.querySelector("#admin-notice");
    const text = document.querySelector("#admin-notice-text");
    const close = document.querySelector("#admin-notice-close");
    let timer = null;

    function hide() {
        clearTimeout(timer);
        box.hidden = true;
    }

    function show(message) {
        clearTimeout(timer);
        text.textContent = message;
        box.title = message;
        box.hidden = false;
        timer = setTimeout(hide, hideAfterMs);
    }

    function reloadWith(message) {
        sessionStorage.setItem(storageKey, message);
        window.location.reload();
    }

    function goWith(url, message) {
        sessionStorage.setItem(storageKey, message);
        window.location.assign(url);
    }

    close.addEventListener("click", hide);
    box.addEventListener("mouseenter", () => clearTimeout(timer));
    box.addEventListener("mouseleave", () => { if (!box.hidden) timer = setTimeout(hide, hideAfterMs); });

    const saved = sessionStorage.getItem(storageKey);
    if (saved) {
        sessionStorage.removeItem(storageKey);
        show(saved);
    }

    window.adminNotice = { show, hide, reloadWith, goWith };
})();
