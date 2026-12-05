package com.javaboard.controller.admin.attachment;

import com.javaboard.controller.admin.AdminListPage;
import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.attachment.DownloadLogQueryService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The download history screen: every attachment download and original-image opening, newest first. */
@AdminMenu(value = DownloadLogQueryService.MENU, label = "다운로드 기록")
@AdminPage
public class DownloadLogPageAdminController {

    private final DownloadLogQueryService downloads;

    public DownloadLogPageAdminController(DownloadLogQueryService downloads) {
        this.downloads = downloads;
    }

    /** {@code board} filters by board; {@code page} is 1-based. */
    @GetMapping(value = "/admin/attachment-downloads", produces = MediaType.TEXT_HTML_VALUE)
    public String downloadsPage(@RequestParam(required = false) Long board, @RequestParam(defaultValue = "1") int page,
                                Model model) {
        AdminListPage.show(model, "downloads", page, number -> downloads.page(board, number));
        model.addAttribute("boards", downloads.boards());
        model.addAttribute("boardId", board);
        model.addAttribute("retentionDays", downloads.retentionDays());
        return "admin/attachment-downloads";
    }
}
