package com.javaboard.service.policy;

/** How a policy document is agreed to at sign-up. */
public enum PolicyConsent {
    /** Only published and linked (the privacy policy discloses; it is not agreed to). */
    NONE("공개 문서"),
    /** Must be agreed to at sign-up. */
    REQUIRED("필수 동의"),
    /** Offered at sign-up and on the member page while administrators switch it on; may be refused or withdrawn. */
    OPTIONAL("선택 동의"),
    /** Agreed to on the form that collects the data (a 상담 문의 board's form), never at sign-up. */
    FORM("문의 폼 동의");

    private final String label;

    PolicyConsent(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
