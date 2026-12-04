package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;
import com.javaboard.dto.common.FieldsMatch;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** The sign-up form ({@code POST /register}). Bound by Spring MVC, so it has setters; they normalize the input. */
@FieldsMatch(field = "password", confirmation = "passwordConfirm")
public class RegisterForm {

    @NotBlank(message = "아이디를 입력하세요.")
    @Pattern(regexp = AccountRules.USERNAME_PATTERN, message = AccountRules.USERNAME_MESSAGE)
    private String username;

    @NotNull(message = "비밀번호를 입력하세요.")
    @Pattern(regexp = AccountRules.PASSWORD_PATTERN, message = AccountRules.PASSWORD_MESSAGE)
    private String password;

    private String passwordConfirm;

    @NotBlank(message = "닉네임을 입력하세요.")
    @Size(min = 2, max = 30, message = AccountRules.NICKNAME_MESSAGE)
    private String nickname;

    @NotBlank(message = "이메일을 입력하세요.")
    @Email(message = AccountRules.EMAIL_MESSAGE)
    @Size(max = 120, message = AccountRules.EMAIL_MESSAGE)
    private String email;

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getPasswordConfirm() { return passwordConfirm; }
    public String getNickname() { return nickname; }
    public String getEmail() { return email; }

    public void setUsername(String username) { this.username = AccountRules.normalizeUsername(username); }
    public void setPassword(String password) { this.password = AccountRules.emptyToNull(password); }
    public void setPasswordConfirm(String passwordConfirm) { this.passwordConfirm = passwordConfirm; }
    public void setNickname(String nickname) { this.nickname = AccountRules.normalizeNickname(nickname); }
    public void setEmail(String email) { this.email = AccountRules.normalizeEmail(email); }

    /** Never expose the password in logs or exception messages. */
    @Override
    public String toString() {
        return "RegisterForm[username=" + username + ", email=" + email + ", nickname=" + nickname + "]";
    }
}
