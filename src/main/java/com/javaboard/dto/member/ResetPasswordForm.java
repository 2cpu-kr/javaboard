package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.FieldsMatch;
import com.javaboard.dto.common.PasswordField;

/** The new password form of a mailed reset link ({@code POST /reset-password}); the link's token rides along hidden. */
@FieldsMatch(field = "password", confirmation = "passwordConfirm")
public class ResetPasswordForm {

    private String token;

    @PasswordField
    private String password;

    private String passwordConfirm;

    public String getToken() { return token; }
    public String getPassword() { return password; }
    public String getPasswordConfirm() { return passwordConfirm; }

    public void setToken(String token) { this.token = token; }
    public void setPassword(String password) { this.password = AccountRules.emptyToNull(password); }
    public void setPasswordConfirm(String passwordConfirm) { this.passwordConfirm = passwordConfirm; }

    /** Never expose the password or the token in logs or exception messages. */
    @Override
    public String toString() {
        return "ResetPasswordForm";
    }
}
