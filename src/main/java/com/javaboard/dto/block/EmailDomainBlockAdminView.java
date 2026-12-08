package com.javaboard.dto.block;

/**
 * An email domain block on the admin screen: the domain as people read it, its stored ASCII form when that differs
 * (internationalized names), the end day (service time zone, {@code null}: no end) and whether it still applies.
 */
public record EmailDomainBlockAdminView(Long id, String domain, String asciiDomain, String reason, String expiresOn,
                                        boolean active, String createdAt) {
}
