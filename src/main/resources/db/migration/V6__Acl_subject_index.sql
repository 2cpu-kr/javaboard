-- ACL rules are also looked up by who they are about: an administrator's admin menu rules on every admin request,
-- and the rules about a member or group removed with them. Index those columns.
CREATE INDEX idx_acl_subject
    ON acl_policies (subject_type, subject_key, resource_type);

-- idx_acl_lookup (resource_type, resource_key, action, priority) repeated the leading columns of the uq_acl_rule
-- unique index, which already serves lookups by resource and action; drop it to spare a write per rule.
DROP INDEX idx_acl_lookup;
