package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.EmailField;
import com.javaboard.dto.common.NicknameField;

/**
 * The details an SNS sign-up needs ({@code POST /register/social}), filled from what the provider shared, with the
 * required agreements. Every new SNS member goes through this form, so nobody signs up without agreeing.
 */
public class SocialSignupForm extends PolicyConsentForm {

    @NicknameField
    private String nickname;

    @EmailField
    private String email;

    public SocialSignupForm() {
    }

    public SocialSignupForm(String nickname, String email) {
        setNickname(nickname);
        setEmail(email);
    }

    public String getNickname() { return nickname; }
    public String getEmail() { return email; }

    public void setNickname(String nickname) { this.nickname = AccountRules.normalizeNickname(nickname); }
    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }

    @Override
    public String toString() {
        return "SocialSignupForm[nickname=" + nickname + ", email=" + email + "]";
    }
}
