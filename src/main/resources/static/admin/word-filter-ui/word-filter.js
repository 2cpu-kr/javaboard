"use strict";

// The word filter page: all lists are saved together through PUT ../api/admin/word-filter; the boxes then show the
// lists as stored (trimmed, repeats merged) and the counters how many words each has.
const request = window.adminApi.client("../api/admin/word-filter");
const form = document.querySelector("#word-filter-form");
const errors = document.querySelector("#word-filter-errors");
const save = form.querySelector("button[type=submit]");
const boxes = [...form.querySelectorAll("textarea")];

function counter(box) {
    return form.querySelector(`.word-count[data-for="${box.name}"]`);
}

function wordCount(text) {
    return new Set(text.split(/[\r\n,]+/).map(word => word.trim()).filter(Boolean)).size;
}

for (const box of boxes) {
    box.addEventListener("input", () => {
        counter(box).textContent = wordCount(box.value);
    });
}

form.addEventListener("submit", async event => {
    event.preventDefault();
    save.disabled = true;
    errors.replaceChildren();
    errors.hidden = true;
    try {
        const lists = Object.fromEntries(boxes.map(box => [box.name, box.value]));
        const saved = await request("", { method: "PUT", json: { lists } });
        for (const list of saved) {
            const box = form.elements[list.id];
            box.value = list.words;
            counter(box).textContent = list.count;
        }
        window.adminNotice.show("금지어를 저장했습니다.");
    } catch (error) {
        window.adminApi.showErrors(errors, error, Object.fromEntries(boxes.map(box => [box.name, box.dataset.label])));
    } finally {
        save.disabled = false;
    }
});
