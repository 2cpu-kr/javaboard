package com.javaboard.service.mail;

/**
 * The SMTP server mails go through, its account (the password stays in the environment) and what every mail needs:
 * the sender address and the site's public address for links.
 */
public record MailServer(String host, int port, String username, MailSecurity security, String from, String siteUrl) {

    /** An absolute link to a path of this site (the path starts with "/"). */
    public String link(String path) {
        return siteUrl + path;
    }
}
