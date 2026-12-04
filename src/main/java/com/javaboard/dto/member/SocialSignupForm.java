package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.EmailField;
import com.javaboard.dto.common.NicknameField;

/**
 * The details an SNS sign-up needs ({@code POST /register/social}), filled from what the provider shared. When the
 * provider shared both and they are valid and free, sign-up finishes without showing this form.
 */
public class SocialSignupForm {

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
