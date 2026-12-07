"use strict";

// Shared by every site page (fragments/head.html).

// Forms marked data-confirm (deleting a post, removing messages, blocking a member) ask before they are sent.
for (const form of document.querySelectorAll("form[data-confirm]")) {
    form.addEventListener("submit", event => {
        if (!window.confirm(form.dataset.confirm)) {
            event.preventDefault();
        }
    });
}

// The new-notifications notice after signing in (fragments/notification :: loginAlert).
document.querySelector("dialog[data-auto-open]")?.showModal();

// Links marked data-popup (the ✉ links, "쪽지" next to a name) open in the one message window. On narrow screens,
// or when the browser blocks popups, the link's own target="_blank" opens it as a tab instead (rel="opener", same
// site, so the tab can still update the badge below).
const MESSAGE_WINDOW = "javaboard-messages";
const narrow = window.matchMedia("(max-width: 640px)");
for (const link of document.querySelectorAll("a[data-popup]")) {
    link.addEventListener("click", event => {
        if (narrow.matches || event.ctrlKey || event.metaKey || event.shiftKey) {
            return;
        }
        const popup = window.open(link.href, MESSAGE_WINDOW, "width=760,height=780,scrollbars=yes,resizable=yes");
        if (popup) {
            event.preventDefault();
            popup.focus();
        }
    });
}

// In the message window: keep the ✉ badge of the page that opened it in step with the unread count, and offer to
// close the window.
const unread = document.body.dataset.unreadCount;
if (unread !== undefined && window.opener && !window.opener.closed) {
    try {
        for (const badge of window.opener.document.querySelectorAll("[data-unread-badge]")) {
            const count = Number(unread);
            badge.textContent = count > 99 ? "99+" : String(count);
            badge.hidden = count === 0;
        }
    } catch {
        // The opener has moved to another site; nothing to update.
    }
    const close = document.querySelector("#popup-close");
    if (close) {
        close.hidden = false;
        close.addEventListener("click", () => window.close());
    }
}

// The message window opened above fits its height to the page, so a longer list (site setting message.page_size)
// makes it taller, within the screen. A tab cannot be resized and is left alone.
if (unread !== undefined && window.name === MESSAGE_WINDOW && window.opener) {
    window.addEventListener("load", () => {
        const content = [...document.body.children].reduce((sum, element) => sum + element.offsetHeight, 0);
        const frame = window.outerHeight - window.innerHeight;
        const wanted = Math.min(screen.availHeight, Math.max(480, content + frame));
        if (Math.abs(wanted - window.outerHeight) > 8) {
            window.resizeTo(window.outerWidth, wanted);
        }
    });
}
