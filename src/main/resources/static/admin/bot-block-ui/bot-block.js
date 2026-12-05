"use strict";

// The bot block page: the rules, the empty User-Agent switch and robots.txt are saved together through
// PUT ../api/admin/bot-block; the boxes then show the values as stored (trimmed, repeats merged).
const request = window.adminApi.client("../api/admin/bot-block");
const form = document.querySelector("#bot-block-form");
const errors = document.querySelector("#bot-block-errors");
const save = form.querySelector("button[type=submit]");
const rules = form.elements.userAgents;
const robots = form.elements.robotsTxt;
const blockEmpty = form.elements.blockEmpty;
const ruleCount = document.querySelector("#rule-count");

function countRules(text) {
    return new Set(text.split(/\r?\n/).map(rule => rule.trim().toLowerCase()).filter(Boolean)).size;
}

rules.addEventListener("input", () => {
    ruleCount.textContent = countRules(rules.value);
});

form.addEventListener("submit", async event => {
    event.preventDefault();
    save.disabled = true;
    errors.replaceChildren();
    errors.hidden = true;
    try {
        const saved = await request("", {
            method: "PUT",
            json: { userAgents: rules.value, blockEmpty: blockEmpty.checked, robotsTxt: robots.value }
        });
        rules.value = saved.userAgents;
        robots.value = saved.robotsTxt;
        blockEmpty.checked = saved.blockEmpty;
        ruleCount.textContent = saved.ruleCount;
        window.adminNotice.reloadWith("봇 차단 설정을 저장했습니다.");
    } catch (error) {
        window.adminApi.showErrors(errors, error, { userAgents: rules.dataset.label, robotsTxt: robots.dataset.label });
        save.disabled = false;
    }
});
