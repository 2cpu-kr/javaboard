package com.javaboard.dto.message;

/**
 * One opened message as its viewer sees it: from the inbox ({@code received}: the sender is the counterpart) or the
 * sent box. {@code counterpartNickname} is {@code null} once that member is gone, so there is nobody to answer or block.
 */
public record MessageView(Long id, MessageBox box, String counterpart, String counterpartNickname, String title,
                          String content, String sentAt, String readAt, boolean counterpartBlocked) {

    public boolean received() {
        return box == MessageBox.INBOX;
    }

    public boolean canAnswer() {
        return received() && counterpartNickname != null && !counterpartBlocked;
    }
}
