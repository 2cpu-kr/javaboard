package com.javaboard.service.member;

/** A member changed their own email on 내 정보, published in that transaction (the new one is not verified yet). */
public record MemberEmailChangedEvent(Long userId) {
}
