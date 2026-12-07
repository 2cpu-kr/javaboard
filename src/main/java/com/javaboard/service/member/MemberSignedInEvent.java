package com.javaboard.service.member;

/** An account signed in (form or SNS, members and administrators), published in {@link LastLoginService}'s transaction. */
public record MemberSignedInEvent(Long userId) {
}
