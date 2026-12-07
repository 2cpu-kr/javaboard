package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.EmailField;
import com.javaboard.dto.common.UsernameField;

/** The password recovery form ({@code POST /find-password}): a reset link goes out when both belong to one member. */
public class FindPasswordForm {

    @UsernameField
    private String username;

    @EmailField
    private String email;

    public String getUsername() { return username; }
    public String getEmail() { return email; }

    public void setUsername(String username) { this.username = AccountRules.normalizeUsername(username); }
    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }
}
