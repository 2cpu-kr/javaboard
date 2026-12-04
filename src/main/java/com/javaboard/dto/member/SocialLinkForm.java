package com.javaboard.dto.member;

import jakarta.validation.constraints.NotBlank;

/** Linking an SNS account to the existing account with the same email ({@code POST /login/social/link}). */
public class SocialLinkForm {

    @NotBlank(message = "비밀번호를 입력하세요.")
    private String password;

    public String getPassword() { return password; }

    public void setPassword(String password) { this.password = password; }

    @Override
    public String toString() {
        return "SocialLinkForm[]";
    }
}
