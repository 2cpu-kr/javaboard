package com.javaboard.controller.admin.audit;

import com.javaboard.controller.admin.AdminListPage;
import com.javaboard.service.audit.AuditLogReader;
import org.springframework.ui.Model;

/**
 * One audit log screen ({@code admin/audit-logs.html}, shared by all four): its menu key (page {@code /admin/<menu>}),
 * heading, description, and whether rows have an outcome column.
 */
record AuditLogScreen(String menu, String title, String description, boolean outcomes) {

    static final AuditLogScreen ADMIN = new AuditLogScreen("audit-logs", "관리자 감사 로그",
            "관리자가 바꾼 설정·회원·게시판·관리자 계정 기록", false);
    static final AuditLogScreen MEMBER = new AuditLogScreen("member-audit-logs", "회원 감사 로그",
            "회원 본인의 가입·정보 수정·탈퇴·SNS 연동 기록", false);
    static final AuditLogScreen BOARD = new AuditLogScreen("board-audit-logs", "게시판 감사 로그",
            "회원의 글·댓글 작성·수정·삭제와 게시판 관리자의 공지·삭제 기록", false);
    static final AuditLogScreen SECURITY = new AuditLogScreen("security-logs", "보안 로그",
            "로그인 성공·실패와 접근 거부 기록", true);

    /** Puts one page (1-based) of the reader's logs and this screen into the model; returns the view. */
    String show(Model model, int page, AuditLogReader<?> reader) {
        AdminListPage.show(model, "logs", page, reader::findPage);
        model.addAttribute("screen", this);
        return "admin/audit-logs";
    }
}
