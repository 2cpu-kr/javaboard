package com.javaboard.domain.audit;

/**
 * Values of {@code admin_access_logs.action}. Administrator actions carry the endpoint they are recorded for and
 * the type of record they change; security events are recorded with the path of the request that caused them.
 * Add a constant here (and a badge color in {@code AuditActionBadges}) for each new audited action.
 */
public enum AuditAction {

    /** A successful form sign-in. */
    LOGIN_SUCCESS("POST", "/login", null),
    /** A refused sign-in (form or HTTP Basic). */
    LOGIN_FAILURE(null, null, null),
    /** A request refused for missing sign-in or rights. */
    ACCESS_DENIED(null, null, null),

    SITE_SETTING_UPDATE("PUT", "/api/admin/settings", "SITE_SETTING"),

    ADMIN_USER_CREATE("POST", "/api/admin/users", "ADMIN_USER"),
    ADMIN_USER_UPDATE("PUT", "/api/admin/users/{id}", "ADMIN_USER"),
    ADMIN_USER_DELETE("DELETE", "/api/admin/users/{id}", "ADMIN_USER"),

    MEMBER_CREATE("POST", "/api/admin/members", "MEMBER"),
    MEMBER_GROUP_UPDATE("PATCH", "/api/admin/members/{id}/groups", "MEMBER"),
    MEMBER_STATUS_UPDATE("PATCH", "/api/admin/members/{id}/status", "MEMBER"),
    MEMBER_DELETE("DELETE", "/api/admin/members/{id}", "MEMBER"),
    MEMBER_PURGE("DELETE", "/api/admin/withdrawn-members/{id}", "MEMBER"),

    /** Actions members take on their own account (sign-up, profile page). */
    MEMBER_REGISTER("POST", "/register", "MEMBER"),
    MEMBER_UPDATE("POST", "/my/profile", "MEMBER"),
    MEMBER_WITHDRAW("POST", "/my/withdraw", "MEMBER"),

    GROUP_CREATE("POST", "/api/admin/member-groups", "MEMBER_GROUP"),
    GROUP_UPDATE("PUT", "/api/admin/member-groups/{id}", "MEMBER_GROUP"),
    GROUP_DELETE("DELETE", "/api/admin/member-groups/{id}", "MEMBER_GROUP");

    private final String httpMethod;
    private final String path;
    private final String targetType;

    AuditAction(String httpMethod, String path, String targetType) {
        this.httpMethod = httpMethod;
        this.path = path;
        this.targetType = targetType;
    }

    /** HTTP method of the audited endpoint, or {@code null} for security events. */
    public String httpMethod() {
        return httpMethod;
    }

    /** Path pattern of the audited endpoint, or {@code null} for security events. */
    public String path() {
        return path;
    }

    /** Kind of record the action changes ({@code admin_access_logs.target_type}), or {@code null}. */
    public String targetType() {
        return targetType;
    }
}
