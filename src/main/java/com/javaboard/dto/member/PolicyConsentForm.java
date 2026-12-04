package com.javaboard.dto.member;

import jakarta.validation.constraints.AssertTrue;

/**
 * The required agreements of a sign-up form (username or SNS): the terms of service and the privacy policy, shown with
 * {@code fragments/form :: policyConsent}. Both must be checked; the member's agreement time is then stored
 * ({@code users.terms_agreed_at}, {@code users.privacy_agreed_at}).
 */
public abstract class PolicyConsentForm {

    @AssertTrue(message = "이용약관에 동의해 주세요.")
    private boolean agreeTerms;

    @AssertTrue(message = "개인정보처리방침에 동의해 주세요.")
    private boolean agreePrivacy;

    public boolean isAgreeTerms() { return agreeTerms; }
    public boolean isAgreePrivacy() { return agreePrivacy; }

    public void setAgreeTerms(boolean agreeTerms) { this.agreeTerms = agreeTerms; }
    public void setAgreePrivacy(boolean agreePrivacy) { this.agreePrivacy = agreePrivacy; }
}
