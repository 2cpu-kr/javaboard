package com.javaboard.dto.message;

/**
 * One line of a box: the other member's name ("탈퇴한 회원" once gone), title, when it was sent, and when the receiver
 * read it ({@code null} while unread).
 */
public record MessageRow(Long id, String counterpart, String title, String sentAt, String readAt) {

    public boolean read() {
        return readAt != null;
    }
}
