package com.javaboard.dto.message;

import com.javaboard.dto.common.AccountRules;
import jakarta.validation.constraints.NotBlank;

/** Blocks a member by exact nickname. */
public class BlockForm {

    @NotBlank(message = "차단할 회원의 닉네임을 입력하세요.")
    private String nickname;

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = AccountRules.normalizeNickname(nickname); }
}
