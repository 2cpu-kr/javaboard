package com.javaboard.controller.admin.report;

import com.javaboard.controller.admin.AdminListPage;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.report.BoardReportQueryService;
import com.javaboard.service.report.ReportReasons;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The reports screen: the reasons members pick from (saved through the API) and the reports, newest first. */
@AdminMenu(value = BoardReportQueryService.MENU, label = "신고 관리")
@AdminPage
public class ReportPageAdminController {

    private final BoardReportQueryService reports;
    private final ReportReasons reasons;

    public ReportPageAdminController(BoardReportQueryService reports, ReportReasons reasons) {
        this.reports = reports;
        this.reasons = reasons;
    }

    /** {@code board} filters by board; {@code page} is 1-based. */
    @GetMapping(value = "/admin/reports", produces = MediaType.TEXT_HTML_VALUE)
    public String reportsPage(@RequestParam(required = false) Long board, @RequestParam(defaultValue = "1") int page,
                              Model model) {
        AdminListPage.show(model, "reports", page, number -> reports.page(board, number));
        model.addAttribute("boards", reports.boards());
        model.addAttribute("boardId", board);
        model.addAttribute("reasons", String.join("\n", reasons.list()));
        model.addAttribute("reasonCount", reasons.list().size());
        model.addAttribute("maxReasons", ReportReasons.MAX_REASONS);
        model.addAttribute("other", ReportReasons.OTHER);
        return "admin/reports";
    }
}
