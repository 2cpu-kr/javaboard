package com.javaboard.dto.member;

import jakarta.validation.constraints.NotBlank;

/** Withdrawing from the member's page ({@code POST /my/withdraw}): the password confirms it. */
public class WithdrawForm {

    @NotBlank(message = "비밀번호를 입력하세요.")
    private String password;

    public String getPassword() { return password; }

    public void setPassword(String password) { this.password = password; }

    @Override
    public String toString() {
        return "WithdrawForm[]";
    }
}
