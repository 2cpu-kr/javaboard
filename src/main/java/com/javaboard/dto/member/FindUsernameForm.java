package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.EmailField;

/** The username recovery form ({@code POST /find-id}). */
public class FindUsernameForm {

    @EmailField
    private String email;

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }
}
