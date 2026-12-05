"use strict";

// The post form's files (fragments/attachment :: form): files that the board would refuse are taken out of the choice
// at once with a notice saying why (too many, too big, another type, not an image), so they are never sent. The server
// checks everything again; images are recognized there by their content.
const IMAGE_TYPES = ["image/png", "image/jpeg", "image/gif", "image/webp"];

for (const box of document.querySelectorAll("fieldset.attachment-form")) {
    const input = box.querySelector("input[type=file]");
    if (!input) {
        continue;
    }
    const notice = box.querySelector(".attachment-notice");
    const rules = box.dataset;
    const maxCount = Number(rules.maxCount);
    const maxBytes = Number(rules.maxBytes);
    const imagesOnly = rules.imagesOnly === "true";
    const extensions = rules.extensions ? rules.extensions.split(",") : [];

    function kept() {
        const removed = box.querySelectorAll("input[name=removeFiles]:checked").length;
        return Number(rules.existing) - removed;
    }

    function refusal(file) {
        if (imagesOnly && !IMAGE_TYPES.includes(file.type)) {
            return `${file.name}: 이미지 파일(PNG, JPEG, GIF, WebP)만 첨부할 수 있습니다.`;
        }
        const extension = file.name.includes(".") ? file.name.split(".").pop().toLowerCase() : "";
        if (!imagesOnly && extensions.length > 0 && !extensions.includes(extension)) {
            return `${file.name}: 첨부할 수 있는 파일 형식은 ${extensions.join(", ")}입니다.`;
        }
        if (file.size > maxBytes) {
            return `${file.name}: 파일은 ${rules.maxSize}까지 첨부할 수 있습니다.`;
        }
        return null;
    }

    function check() {
        const accepted = new DataTransfer();
        const messages = [];
        for (const file of input.files) {
            const reason = refusal(file);
            if (reason) {
                messages.push(reason);
            } else if (kept() + accepted.files.length >= maxCount) {
                messages.push(`${file.name}: 파일은 ${maxCount}개까지 첨부할 수 있습니다.`);
            } else {
                accepted.items.add(file);
            }
        }
        if (messages.length > 0) {
            input.files = accepted.files;
            notice.textContent = messages.join(" ") + " 이 파일은 첨부하지 않았습니다.";
            notice.hidden = false;
            window.alert(messages.join("\n") + "\n\n이 파일은 첨부하지 않았습니다.");
        } else {
            notice.hidden = true;
        }
    }

    input.addEventListener("change", check);
    for (const removal of box.querySelectorAll("input[name=removeFiles]")) {
        removal.addEventListener("change", () => input.files.length > 0 && check());
    }
}
