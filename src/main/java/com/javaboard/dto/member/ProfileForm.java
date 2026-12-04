package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.FieldsMatch;
import com.javaboard.dto.common.EmailField;
import com.javaboard.dto.common.NicknameField;
import jakarta.validation.constraints.Pattern;

/**
 * The profile form on the member's page ({@code POST /my/profile}). Every change needs the current password, or the
 * username for an account without one (SNS sign-up); {@code MemberSelfService} checks which. A blank new password
 * keeps the current one (an account without a password gets its first).
 */
@FieldsMatch(field = "newPassword", confirmation = "newPasswordConfirm")
public class ProfileForm {

    @NicknameField
    private String nickname;

    @EmailField
    private String email;

    @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
    private String newPassword;

    private String newPasswordConfirm;

    /** Confirms the change for an account with a password. */
    private String currentPassword;

    /** Confirms the change for an account without a password (SNS sign-up): the member types their username. */
    private String confirmUsername;

    public ProfileForm() {
    }

    /** The form filled with the stored values (passwords stay empty). */
    public ProfileForm(String nickname, String email) {
        this.nickname = nickname;
        this.email = email;
    }

    public String getNickname() { return nickname; }
    public String getEmail() { return email; }
    public String getNewPassword() { return newPassword; }
    public String getNewPasswordConfirm() { return newPasswordConfirm; }
    public String getCurrentPassword() { return currentPassword; }
    public String getConfirmUsername() { return confirmUsername; }

    public void setNickname(String nickname) { this.nickname = AccountRules.normalizeNickname(nickname); }
    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }
    public void setNewPassword(String newPassword) { this.newPassword = AccountRules.emptyToNull(newPassword); }
    public void setNewPasswordConfirm(String newPasswordConfirm) { this.newPasswordConfirm = newPasswordConfirm; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public void setConfirmUsername(String confirmUsername) { this.confirmUsername = AccountRules.normalizeUsername(confirmUsername); }

    /** Never expose passwords in logs or exception messages. */
    @Override
    public String toString() {
        return "ProfileForm[nickname=" + nickname + ", email=" + email + "]";
    }
}
