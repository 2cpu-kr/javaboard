package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.FieldsMatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * The profile form on the member's page ({@code POST /my/profile}). Every change needs the current password; a
 * blank new password keeps the current one.
 */
@FieldsMatch(field = "newPassword", confirmation = "newPasswordConfirm")
public class ProfileForm {

    @NotBlank(message = "닉네임을 입력하세요.")
    @Size(min = 2, max = 30, message = AccountRules.NICKNAME_MESSAGE)
    private String nickname;

    @NotBlank(message = "이메일을 입력하세요.")
    @Email(message = AccountRules.EMAIL_MESSAGE)
    @Size(max = 120, message = AccountRules.EMAIL_MESSAGE)
    private String email;

    @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
    private String newPassword;

    private String newPasswordConfirm;

    @NotBlank(message = "현재 비밀번호를 입력하세요.")
    private String currentPassword;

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

    public void setNickname(String nickname) { this.nickname = AccountRules.normalizeNickname(nickname); }
    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }
    public void setNewPassword(String newPassword) { this.newPassword = AccountRules.emptyToNull(newPassword); }
    public void setNewPasswordConfirm(String newPasswordConfirm) { this.newPasswordConfirm = newPasswordConfirm; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }

    /** Never expose passwords in logs or exception messages. */
    @Override
    public String toString() {
        return "ProfileForm[nickname=" + nickname + ", email=" + email + "]";
    }
}
