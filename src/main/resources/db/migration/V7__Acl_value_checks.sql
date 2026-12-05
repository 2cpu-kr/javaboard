-- acl_policies values are read as Java enums (AclSubjectType, AclPermission, AclEffect): a row with any other value
-- would make every permission check that loads it fail. Refuse such rows; a new enum constant needs a migration
-- widening these lists (FlywayMigrationTest checks they match the enums).
ALTER TABLE acl_policies ADD CONSTRAINT ck_acl_subject_type
    CHECK (subject_type IN ('USER', 'GROUP', 'MEMBERS', 'EVERYONE', 'ADMIN'));
ALTER TABLE acl_policies ADD CONSTRAINT ck_acl_action
    CHECK (action IN ('READ', 'WRITE', 'DELETE', 'DOWNLOAD', 'MANAGE'));
ALTER TABLE acl_policies ADD CONSTRAINT ck_acl_effect
    CHECK (effect IN ('ALLOW', 'DENY'));

-- V5 seeded every ADMIN, including administrators already deleted (inactive or withdrawn). Deleting an administrator
-- now drops their admin menu rules; drop the ones left from before, and any about an administrator that is gone.
DELETE FROM acl_policies
WHERE subject_type = 'ADMIN'
  AND subject_key NOT IN (
      SELECT CAST(a.id AS VARCHAR(100))
      FROM admin_users a
      JOIN users u ON u.id = a.user_id
      WHERE a.is_active = TRUE AND u.status <> 'WITHDRAWN');
