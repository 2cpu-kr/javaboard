package com.javaboard.service.common;

import com.javaboard.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Links administrators give things on the site (banners, popups): absolute http(s) addresses only. */
public final class LinkUrls {

    private LinkUrls() {
    }

    /** An absolute http or https address with a host (no javascript: or relative links); null stays null. */
    public static String checked(String link) {
        if (link == null) {
            return null;
        }
        try {
            var uri = new URI(link);
            var scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((scheme.equals("http") || scheme.equals("https")) && uri.getHost() != null) {
                return link;
            }
        } catch (URISyntaxException invalid) {
            // Refused below.
        }
        throw new BusinessException(HttpStatus.BAD_REQUEST, "linkUrl",
                "링크 주소는 http:// 또는 https://로 시작하는 전체 주소여야 합니다.");
    }
}
