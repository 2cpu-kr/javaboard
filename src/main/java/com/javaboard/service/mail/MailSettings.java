package com.javaboard.service.mail;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Locale;

/**
 * Whether the site can send mail: an SMTP host ({@code JAVABOARD_MAIL_HOST}), a sender address
 * ({@code JAVABOARD_MAIL_FROM}) and the site's public address ({@code JAVABOARD_SITE_URL}, for links in mails) must all
 * be set and valid. Read once at startup; a missing or invalid value leaves mail off and logs which setting is wrong
 * (never its value).
 */
@Component
public class MailSettings {

    private static final Logger log = LoggerFactory.getLogger(MailSettings.class);

    private final String from;
    private final String siteUrl;

    public MailSettings(@Value("${spring.mail.host:}") String host, @Value("${javaboard.mail.from:}") String from,
                        @Value("${javaboard.site-url:}") String siteUrl) {
        var parsedFrom = sender(from);
        var parsedSiteUrl = siteUrl(siteUrl);
        var on = !host.isBlank() && parsedFrom != null && parsedSiteUrl != null;
        if (!on && !(host.isBlank() && from.isBlank() && siteUrl.isBlank())) {
            log.warn("Mail is off: set a valid JAVABOARD_MAIL_HOST, JAVABOARD_MAIL_FROM (an email address) and "
                    + "JAVABOARD_SITE_URL (http:// or https:// address without a path)");
        }
        this.from = on ? parsedFrom : null;
        this.siteUrl = on ? parsedSiteUrl : null;
    }

    public boolean configured() {
        return from != null;
    }

    /** The sender address; only when {@link #configured()}. */
    public String from() {
        return from;
    }

    /** An absolute link to a path of this site (the path starts with "/"); only when {@link #configured()}. */
    public String link(String path) {
        return siteUrl + path;
    }

    private static String sender(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            var address = new InternetAddress(value.strip(), true);
            return address.toString();
        } catch (AddressException e) {
            return null;
        }
    }

    /** {@code scheme://host[:port]} without a trailing slash; null when it is not an http(s) address without a path. */
    static String siteUrl(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            var uri = URI.create(value.strip().replaceAll("/+$", ""));
            var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!(scheme.equals("http") || scheme.equals("https")) || uri.getHost() == null || uri.getRawUserInfo() != null
                    || !(uri.getRawPath() == null || uri.getRawPath().isEmpty()) || uri.getRawQuery() != null
                    || uri.getRawFragment() != null) {
                return null;
            }
            return scheme + "://" + uri.getRawAuthority();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
