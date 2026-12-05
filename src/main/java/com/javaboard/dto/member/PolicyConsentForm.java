package com.javaboard.dto.member;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * The agreements of a sign-up form (username or SNS), shown with {@code fragments/form :: policyConsent}: the required
 * terms of service and consent to collecting and using personal data (both must be checked), and the optional
 * agreements administrators switched on ({@code optionalConsents}, the document ids checked; others are ignored).
 */
public abstract class PolicyConsentForm {

    @AssertTrue(message = "이용약관에 동의해 주세요.")
    private boolean agreeTerms;

    @AssertTrue(message = "개인정보 수집·이용에 동의해 주세요.")
    private boolean agreeCollection;

    @Size(max = 20)
    private List<String> optionalConsents = new ArrayList<>();

    public boolean isAgreeTerms() { return agreeTerms; }
    public boolean isAgreeCollection() { return agreeCollection; }
    public List<String> getOptionalConsents() { return optionalConsents; }

    public void setAgreeTerms(boolean agreeTerms) { this.agreeTerms = agreeTerms; }
    public void setAgreeCollection(boolean agreeCollection) { this.agreeCollection = agreeCollection; }
    public void setOptionalConsents(List<String> optionalConsents) {
        this.optionalConsents = optionalConsents == null ? new ArrayList<>() : optionalConsents;
    }
}
