package com.javaboard.dto.member;

import com.javaboard.dto.common.AccountRules;

/**
 * Withdrawing from the member's page ({@code POST /my/withdraw}): the password confirms it, or the username for an
 * account without a password (SNS sign-up); {@code MemberSelfService} checks which.
 */
public class WithdrawForm {

    private String password;

    private String withdrawUsername;

    public String getPassword() { return password; }
    public String getWithdrawUsername() { return withdrawUsername; }

    public void setPassword(String password) { this.password = password; }
    public void setWithdrawUsername(String withdrawUsername) { this.withdrawUsername = AccountRules.normalizeUsername(withdrawUsername); }

    @Override
    public String toString() {
        return "WithdrawForm[]";
    }
}
