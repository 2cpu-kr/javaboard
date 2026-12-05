"use strict";

// The message window's pages (templates/messages/).

// A box: the header checkbox checks every row.
const selectAll = document.querySelector("#select-all");
if (selectAll) {
    selectAll.addEventListener("change", () => {
        for (const box of document.querySelectorAll(".message-check")) {
            box.checked = selectAll.checked;
        }
    });
}

// The message form: receivers are added one exact nickname at a time. Each is checked with the server first and
// shown as a removable name; the form sends them as hidden "recipients" fields. Without this script the text box
// itself is sent as one receiver.
const picker = document.querySelector("#recipient-picker");
if (picker) {
    const input = picker.querySelector("#recipient-input");
    const add = picker.querySelector("#recipient-add");
    const list = picker.querySelector("#recipient-list");
    const status = picker.querySelector("#recipient-status");
    const max = Number(picker.dataset.max);
    const checkUrl = picker.dataset.checkUrl;

    const chosen = () => [...list.querySelectorAll("input[name=recipients]")].map(field => field.value);

    function show(message, error) {
        status.textContent = message;
        status.classList.toggle("text-rose-700", error);
        status.classList.toggle("text-slate-500", !error);
    }

    function addChip(nickname) {
        const item = document.createElement("li");
        item.className = "recipient-chip inline-flex items-center gap-1 rounded-full bg-indigo-50 py-1 pl-3 pr-1 text-sm text-indigo-800 ring-1 ring-inset ring-indigo-200";
        const name = document.createElement("span");
        name.textContent = nickname;
        const field = document.createElement("input");
        field.type = "hidden";
        field.name = "recipients";
        field.value = nickname;
        const remove = document.createElement("button");
        remove.type = "button";
        remove.dataset.remove = "";
        remove.className = "flex h-6 w-6 items-center justify-center rounded-full text-indigo-600 hover:bg-indigo-100";
        remove.setAttribute("aria-label", `${nickname} 빼기`);
        remove.textContent = "×";
        item.append(name, field, remove);
        list.append(item);
        wireRemove(remove);
    }

    function wireRemove(button) {
        button.hidden = false;
        button.addEventListener("click", () => {
            button.closest("li").remove();
            input.focus();
        });
    }

    async function addTyped() {
        const nickname = input.value.trim();
        if (!nickname) {
            return;
        }
        if (chosen().includes(nickname)) {
            show(`${nickname}님은 이미 추가했습니다.`, true);
            return;
        }
        if (chosen().length >= max) {
            show(`받는 사람은 한 번에 ${max}명까지 지정할 수 있습니다.`, true);
            return;
        }
        add.disabled = true;
        try {
            const url = new URL(checkUrl, window.location.href);
            url.searchParams.set("nickname", nickname);
            const response = await fetch(url, { headers: { Accept: "application/json" }, credentials: "same-origin" });
            const answer = response.ok ? await response.json() : null;
            if (answer?.available) {
                addChip(answer.nickname);
                input.value = "";
                show(`${answer.nickname}님을 추가했습니다.`, false);
            } else {
                show(answer ? `${nickname}: 쪽지를 받을 수 없는 회원입니다.` : "확인하지 못했습니다. 다시 시도해 주세요.", true);
            }
        } catch {
            show("확인하지 못했습니다. 다시 시도해 주세요.", true);
        } finally {
            add.disabled = false;
            input.focus();
        }
    }

    // From here on the names go as hidden fields; the text box is only for typing. Names the server filled in
    // (a reply, a form sent back with an error) get their remove buttons.
    input.removeAttribute("name");
    for (const button of list.querySelectorAll("button[data-remove]")) {
        wireRemove(button);
    }
    add.hidden = false;
    add.addEventListener("click", addTyped);
    input.addEventListener("keydown", event => {
        if (event.key === "Enter") {
            event.preventDefault();
            addTyped();
        }
    });
    picker.closest("form").addEventListener("submit", event => {
        if (input.value.trim()) {
            event.preventDefault();
            show("입력한 닉네임을 먼저 '추가'하거나 지워 주세요.", true);
        }
    });
}
