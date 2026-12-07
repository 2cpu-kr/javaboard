-- Member levels. A member's level is users.member_level (V1, unused until now): visitors count as level 1, members
-- start at 2 (sign-up, SNS sign-up and members registered by administrators) and administrators set 1 (a sanctioned
-- member, treated as a visitor) up to the highest level. Administrator accounts always count as the highest level.
-- member_levels holds one row per level, 1 to the highest (rows filled at startup when empty): its name and icon
-- (an image file the site serves); the number of rows is the highest level, which administrators raise or lower.
CREATE TABLE member_levels (
    level_no INT NOT NULL,
    name VARCHAR(30) NOT NULL,
    icon_file VARCHAR(64),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_member_levels PRIMARY KEY (level_no),
    CONSTRAINT ck_member_levels_level CHECK (level_no BETWEEN 1 AND 100)
);

UPDATE users SET member_level = 2;
ALTER TABLE users ALTER COLUMN member_level SET DEFAULT 2;
ALTER TABLE users ADD CONSTRAINT ck_users_member_level CHECK (member_level BETWEEN 1 AND 100);

-- Board permissions are given by level ("level n and above"): everyone becomes level 1 and all members level 2.
ALTER TABLE acl_policies DROP CONSTRAINT ck_acl_subject_type;
UPDATE acl_policies SET subject_type = 'LEVEL', subject_key = '1' WHERE subject_type = 'EVERYONE';
UPDATE acl_policies SET subject_type = 'LEVEL', subject_key = '2' WHERE subject_type = 'MEMBERS';
ALTER TABLE acl_policies ADD CONSTRAINT ck_acl_subject_type
    CHECK (subject_type IN ('USER', 'GROUP', 'LEVEL', 'ADMIN'));

-- Seeing a board's list becomes its own permission (LIST), apart from reading its posts (READ). Whoever reads a
-- board's posts now also sees its list, so nothing changes until administrators set them apart.
ALTER TABLE acl_policies DROP CONSTRAINT ck_acl_action;
ALTER TABLE acl_policies ADD CONSTRAINT ck_acl_action
    CHECK (action IN ('LIST', 'READ', 'WRITE', 'REPLY', 'COMMENT', 'DELETE', 'DOWNLOAD', 'MANAGE'));
INSERT INTO acl_policies (resource_type, resource_key, action, subject_type, subject_key, effect, priority, created_at)
SELECT resource_type, resource_key, 'LIST', subject_type, subject_key, effect, priority, created_at
FROM acl_policies
WHERE action = 'READ' AND resource_type IN ('BOARD_GROUP', 'BOARD');
