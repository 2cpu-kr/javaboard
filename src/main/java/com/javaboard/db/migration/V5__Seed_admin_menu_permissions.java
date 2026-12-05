package com.javaboard.db.migration;

import com.javaboard.config.StorageTimeZone;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Admin menus became permission-checked (ADMIN_MENU rules, deny by default), so every administrator (ADMIN) that
 * exists when this runs keeps what they could do before: view and change on each menu of the time. Administrators
 * added later start with none. A Java migration (picked up by Spring Boot as a bean) so {@code created_at} is the
 * wall-clock time of the storage time zone, not the database clock.
 */
@Component
public class V5__Seed_admin_menu_permissions extends BaseJavaMigration {

    /** The admin menus granted per administrator when admin menu permissions were introduced. */
    static final List<String> MENUS =
            List.of("audit-logs", "member-groups", "members", "policies", "settings", "users", "withdrawn-members");
    static final List<String> PERMISSIONS = List.of("READ", "MANAGE");

    private final StorageTimeZone storageTimeZone;

    public V5__Seed_admin_menu_permissions(StorageTimeZone storageTimeZone) {
        this.storageTimeZone = storageTimeZone;
    }

    @Override
    public void migrate(Context context) throws Exception {
        var connection = context.getConnection();
        var admins = new ArrayList<Long>();
        try (var query = connection.prepareStatement("SELECT id FROM admin_users WHERE admin_role = 'ADMIN' ORDER BY id");
             var rows = query.executeQuery()) {
            while (rows.next()) {
                admins.add(rows.getLong(1));
            }
        }
        if (admins.isEmpty()) {
            return;
        }
        var now = LocalDateTime.ofInstant(Instant.now(), storageTimeZone.zone());
        try (var insert = connection.prepareStatement("INSERT INTO acl_policies (resource_type, resource_key, action, "
                + "subject_type, subject_key, effect, priority, created_at) VALUES ('ADMIN_MENU', ?, ?, 'ADMIN', ?, 'ALLOW', 100, ?)")) {
            for (var admin : admins) {
                for (var menu : MENUS) {
                    for (var permission : PERMISSIONS) {
                        insert.setString(1, menu);
                        insert.setString(2, permission);
                        insert.setString(3, String.valueOf(admin));
                        insert.setObject(4, now);
                        insert.addBatch();
                    }
                }
            }
            insert.executeBatch();
        }
    }
}
