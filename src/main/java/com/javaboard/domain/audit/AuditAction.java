package com.javaboard.domain.audit;

/**
 * Values of {@code admin_access_logs.action}. Administrator actions carry the endpoint they are recorded for and
 * the type of record they change; security events are recorded with the path of the request that caused them.
 * Add a constant here (and a badge color in {@code AuditActionBadges}) for each new audited action.
 */
public enum AuditAction {

    /** A successful form sign-in of a member. */
    LOGIN_SUCCESS("POST", "/login", null),
    /** A successful form sign-in of an administrator, on the admin sign-in page. */
    ADMIN_LOGIN_SUCCESS("POST", "/admin/login", null),
    /** A successful sign-in through an SNS provider (detail: {@code provider=<id>}). */
    SOCIAL_LOGIN_SUCCESS("GET", "/login/oauth2/code/{provider}", null),
    /** A refused sign-in (form or HTTP Basic). */
    LOGIN_FAILURE(null, null, null),
    /** A request refused for missing sign-in or rights. */
    ACCESS_DENIED(null, null, null),

    SITE_SETTING_UPDATE("PUT", "/api/admin/settings", "SITE_SETTING"),

    ADMIN_USER_CREATE("POST", "/api/admin/users", "ADMIN_USER"),
    ADMIN_USER_UPDATE("PUT", "/api/admin/users/{id}", "ADMIN_USER"),
    ADMIN_USER_DELETE("DELETE", "/api/admin/users/{id}", "ADMIN_USER"),

    ACL_UPDATE("PUT", "/api/admin/acl/{resourceType}/{resourceKey}", "ACL"),
    ADMIN_PERMISSION_UPDATE("PUT", "/api/admin/users/{id}/menu-permissions", "ADMIN_USER"),

    MEMBER_CREATE("POST", "/api/admin/members", "MEMBER"),
    MEMBER_GROUP_UPDATE("PATCH", "/api/admin/members/{id}/groups", "MEMBER"),
    MEMBER_STATUS_UPDATE("PATCH", "/api/admin/members/{id}/status", "MEMBER"),
    MEMBER_DELETE("DELETE", "/api/admin/members/{id}", "MEMBER"),
    MEMBER_PURGE("DELETE", "/api/admin/withdrawn-members/{id}", "MEMBER"),

    /** Actions members take on their own account (sign-up, profile page). */
    MEMBER_REGISTER("POST", "/register", "MEMBER"),
    MEMBER_UPDATE("POST", "/my/profile", "MEMBER"),
    MEMBER_WITHDRAW("POST", "/my/withdraw", "MEMBER"),
    /** The generated username of an SNS sign-up replaced by the member (allowed once). */
    MEMBER_USERNAME_CHANGE("POST", "/my/username", "MEMBER"),
    /**
     * SNS sign-up and links (detail: {@code provider=<id>}). Both finish where the provider sends the browser back, or
     * on the page that asks what was missing (sign-up details, or the existing account's password).
     */
    MEMBER_SOCIAL_REGISTER("GET", "/login/oauth2/code/{provider}", "MEMBER"),
    MEMBER_SOCIAL_LINK("GET", "/login/oauth2/code/{provider}", "MEMBER"),
    MEMBER_SOCIAL_UNLINK("POST", "/my/social/{provider}/unlink", "MEMBER"),

    GROUP_CREATE("POST", "/api/admin/member-groups", "MEMBER_GROUP"),
    GROUP_UPDATE("PUT", "/api/admin/member-groups/{id}", "MEMBER_GROUP"),
    GROUP_DELETE("DELETE", "/api/admin/member-groups/{id}", "MEMBER_GROUP"),

    BOARD_GROUP_CREATE("POST", "/api/admin/board-groups", "BOARD_GROUP"),
    BOARD_GROUP_UPDATE("PUT", "/api/admin/board-groups/{id}", "BOARD_GROUP"),
    BOARD_GROUP_DELETE("DELETE", "/api/admin/board-groups/{id}", "BOARD_GROUP"),
    BOARD_CREATE("POST", "/api/admin/boards", "BOARD"),
    BOARD_UPDATE("PUT", "/api/admin/boards/{id}", "BOARD"),
    BOARD_DELETE("DELETE", "/api/admin/boards/{id}", "BOARD"),

    /** Posts by members (actor: the member; target: the post; detail: {@code board=<code>}). */
    ARTICLE_CREATE("POST", "/boards/{code}/write", "ARTICLE"),
    ARTICLE_REPLY("POST", "/boards/{code}/{id}/reply", "ARTICLE"),
    ARTICLE_UPDATE("POST", "/boards/{code}/{id}/edit", "ARTICLE"),
    /** Also by a board manager deleting someone else's post (detail {@code moderated=true}). */
    ARTICLE_DELETE("POST", "/boards/{code}/{id}/delete", "ARTICLE"),
    /** A board manager marking or unmarking a notice (detail {@code notice=true|false}). */
    ARTICLE_NOTICE("POST", "/boards/{code}/{id}/notice", "ARTICLE"),

    /** Comments by members (target: the comment; detail: {@code board=<code>, article=<id>}, {@code parent=<id>} for a reply). */
    COMMENT_CREATE("POST", "/boards/{code}/{id}/comments", "COMMENT"),
    COMMENT_UPDATE("POST", "/boards/{code}/{id}/comments/{commentId}/edit", "COMMENT"),
    /** Also by a board manager ({@code moderated=true}); {@code kept=replies} when the row stays for its replies. */
    COMMENT_DELETE("POST", "/boards/{code}/{id}/comments/{commentId}/delete", "COMMENT");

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
