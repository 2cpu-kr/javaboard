package com.javaboard.dto.block;

/**
 * An IP block on the admin screen: the stored range ({@code 192.168.1.0/24}), its first and last address and size,
 * the end day (service time zone, {@code null}: no end), whether it still blocks, and whether it covers the address of
 * the administrator looking at it.
 */
public record IpBlockAdminView(Long id, String address, String first, String last, long size, String reason,
                               String expiresOn, boolean active, boolean coversViewer, String createdAt) {
}
