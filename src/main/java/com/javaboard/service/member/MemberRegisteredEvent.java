package com.javaboard.service.member;

/** A visitor signed up (form or SNS), published in that transaction. */
public record MemberRegisteredEvent(Long userId) {
}
