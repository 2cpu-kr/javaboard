package com.javaboard.dto.common;

/**
 * Username and password rules shared by every request that creates an account or sets a password
 * (administrators and members), for use in {@code @Pattern}.
 */
public final class AccountRules {

    public static final String USERNAME_PATTERN = "^[a-z0-9][a-z0-9._-]{3,49}$";
    public static final String USERNAME_MESSAGE =
            "아이디는 영문 소문자 또는 숫자로 시작하고, 영문 소문자·숫자·점·밑줄·하이픈으로 4~50자여야 합니다.";

    /** 8–72 printable ASCII characters without spaces (BCrypt reads 72 bytes), with a letter, a digit and a symbol. */
    public static final String PASSWORD_PATTERN =
            "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[\\x21-\\x2F\\x3A-\\x40\\x5B-\\x60\\x7B-\\x7E])[\\x21-\\x7E]{8,72}$";
    public static final String PASSWORD_MESSAGE = "비밀번호는 공백 없이 8~72자로, 영문·숫자·특수문자를 각각 1자 이상 포함해야 합니다.";

    private AccountRules() {
    }
}
