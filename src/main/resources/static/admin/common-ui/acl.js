"use strict";

// The permission table of a member resource (a board, a board group...), shared by the admin pages that own them.
// adminAcl.attach(".edit-acl") opens templates/admin/acl.html :: dialog for each button: data-type and data-key name
// the resource (GET/PUT /api/admin/acl/{type}/{key}), data-name titles the dialog, and data-parent-type,
// data-parent-key and data-parent-name name the resource it follows while it has no rules of its own. A resource that
// follows its parent starts from the parent's checkboxes; saving makes them its own, and "따르기" removes its rules.
(() => {
    const request = window.adminApi.client("../api/admin/acl");
    const permissionLabels = {
        READ: "읽기", WRITE: "글쓰기", REPLY: "답글", COMMENT: "댓글", DELETE: "삭제", DOWNLOAD: "다운로드", MANAGE: "관리"
    };
    const subjectHints = { EVERYONE: "로그인하지 않은 방문자 포함", MEMBERS: "로그인한 정상 회원" };

    const dialog = document.querySelector("#acl-dialog");
    if (!dialog) {
        return;
    }
    const title = dialog.querySelector("#acl-title");
    const status = dialog.querySelector("#acl-status");
    const hidden = dialog.querySelector("#acl-hidden");
    const head = dialog.querySelector("#acl-head");
    const body = dialog.querySelector("#acl-body");
    const errors = dialog.querySelector("#acl-errors");
    const save = dialog.querySelector("#acl-save");
    const inherit = dialog.querySelector("#acl-inherit");
    let target = null;
    let matrix = null;

    function path(type, key) {
        return `${encodeURIComponent(type)}/${encodeURIComponent(key)}`;
    }

    function cell(tag, text, className) {
        const element = document.createElement(tag);
        element.textContent = text;
        if (className) {
            element.className = className;
        }
        return element;
    }

    function granted(source) {
        const set = new Set();
        for (const row of source?.rows ?? []) {
            for (const permission of row.granted) {
                set.add(`${row.subjectType}|${row.subjectKey}|${permission}`);
            }
        }
        return set;
    }

    function render(view, checked) {
        head.replaceChildren(cell("th", "대상", "px-3 py-2"),
            ...view.permissions.map(permission => cell("th", permissionLabels[permission] ?? permission, "px-3 py-2 text-center")));
        for (const th of head.children) {
            th.scope = "col";
        }
        body.replaceChildren(...view.rows.map(row => {
            const tr = document.createElement("tr");
            const label = cell("th", row.label, "px-3 py-2 text-left font-medium text-slate-800");
            label.scope = "row";
            if (subjectHints[row.subjectType]) {
                label.append(cell("span", subjectHints[row.subjectType], "block text-xs font-normal text-slate-500"));
            }
            tr.append(label);
            for (const permission of view.permissions) {
                const td = cell("td", "", "px-3 py-2 text-center");
                const box = document.createElement("input");
                box.type = "checkbox";
                box.className = "acl-grant h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500";
                box.dataset.subjectType = row.subjectType;
                box.dataset.subjectKey = row.subjectKey;
                box.dataset.permission = permission;
                box.checked = checked.has(`${row.subjectType}|${row.subjectKey}|${permission}`);
                box.setAttribute("aria-label", `${row.label} ${permissionLabels[permission] ?? permission}`);
                td.append(box);
                tr.append(td);
            }
            return tr;
        }));
    }

    function describe(view) {
        const parent = target.parentName;
        if (!view.inherited) {
            status.textContent = "이 대상만의 권한입니다. 체크하지 않은 권한은 거부됩니다.";
        } else if (target.parentKey) {
            status.textContent = `자기 권한이 없어 '${parent}'의 권한을 따릅니다(아래는 그 권한). 저장하면 이 대상만의 권한이 됩니다.`;
        } else {
            status.textContent = "권한이 하나도 없어 모두 거부됩니다. 체크해 저장하세요.";
        }
        hidden.hidden = view.hiddenRules === 0;
        hidden.textContent = `화면에 보이지 않는 규칙 ${view.hiddenRules}개(거부 규칙, 다른 우선순위)는 저장해도 그대로 남습니다.`;
        inherit.hidden = !target.parentKey || view.inherited;
        inherit.textContent = `'${parent}' 권한 따르기`;
    }

    async function open(button) {
        target = { ...button.dataset };
        title.textContent = `${target.name} 권한`;
        errors.hidden = true;
        head.replaceChildren();
        body.replaceChildren();
        status.textContent = "불러오는 중…";
        hidden.hidden = true;
        inherit.hidden = true;
        save.disabled = true;
        dialog.showModal();
        try {
            matrix = await request(path(target.type, target.key));
            let checked = granted(matrix);
            if (matrix.inherited && target.parentKey) {
                // The parent's table may be on a menu this administrator cannot read; then start empty.
                checked = granted(await request(path(target.parentType, target.parentKey)).catch(() => null));
            }
            render(matrix, checked);
            describe(matrix);
            save.disabled = false;
        } catch (error) {
            status.textContent = "";
            window.adminApi.showErrors(errors, error);
        }
    }

    async function put(grants, message) {
        save.disabled = inherit.disabled = true;
        try {
            await request(path(target.type, target.key), { method: "PUT", json: { grants } });
            window.adminNotice.reloadWith(message);
        } catch (error) {
            window.adminApi.showErrors(errors, error);
        } finally {
            save.disabled = inherit.disabled = false;
        }
    }

    save.addEventListener("click", () => put([...body.querySelectorAll(".acl-grant:checked")].map(box => ({
        subjectType: box.dataset.subjectType, subjectKey: box.dataset.subjectKey, permission: box.dataset.permission
    })), `'${target.name}' 권한을 저장했습니다.`));
    inherit.addEventListener("click", () => put([], `'${target.name}'이(가) 이제 '${target.parentName}'의 권한을 따릅니다.`));

    function attach(selector) {
        for (const button of document.querySelectorAll(selector)) {
            button.addEventListener("click", () => open(button));
        }
    }

    window.adminAcl = { attach };
})();
