package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.UsernameField;

/** A new username for an account whose username was generated at SNS sign-up ({@code POST /my/username}, once). */
public class UsernameForm {

    @UsernameField
    private String username;

    public String getUsername() { return username; }

    public void setUsername(String username) { this.username = AccountRules.normalizeUsername(username); }
}
