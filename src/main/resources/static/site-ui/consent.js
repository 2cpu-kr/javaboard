"use strict";

// "전체 동의" on the sign-up forms (fragments/form :: policyConsent): checking it checks every required agreement,
// and it follows them (checked only while all are). It has no name, so the server only sees the agreements themselves.
const agreeAll = document.querySelector("#agreeAll");
const agreements = [...document.querySelectorAll(".policy-consent .consent-item")];

if (agreeAll && agreements.length) {
    const follow = () => {
        agreeAll.checked = agreements.every(item => item.checked);
    };
    agreeAll.addEventListener("change", () => {
        agreements.forEach(item => {
            item.checked = agreeAll.checked;
        });
    });
    agreements.forEach(item => item.addEventListener("change", follow));
    follow();
}
