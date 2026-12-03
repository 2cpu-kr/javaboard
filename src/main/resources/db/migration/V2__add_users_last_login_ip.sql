-- Last successful sign-in address, shown with users.last_login_at in the admin lists.
-- VARCHAR(45) fits IPv6 as well, although the server currently records IPv4 only.
ALTER TABLE users ADD COLUMN last_login_ip VARCHAR(45);
