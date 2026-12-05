package com.javaboard.controller.admin.analytics;

import com.javaboard.controller.admin.AdminPage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.analytics.UserAgentStatsQueryService;
import org.springframework.http.MediaType;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** The User-Agent statistics screen: a month's days, its year's months and the busiest User-Agents of a day or month. */
@AdminMenu(value = "agent-stats", label = "User-Agent 통계")
@AdminPage
public class AgentStatsPageAdminController {

    private final UserAgentStatsQueryService agents;

    public AgentStatsPageAdminController(UserAgentStatsQueryService agents) {
        this.agents = agents;
    }

    @GetMapping(value = "/admin/agent-stats", produces = MediaType.TEXT_HTML_VALUE)
    public String agentStatsPage(@RequestParam(required = false) String month, @RequestParam(required = false) String day,
                                 Model model) {
        model.addAttribute("stats", agents.stats(month, day));
        model.addAttribute("topAgents", UserAgentStatsQueryService.TOP_AGENTS);
        return "admin/agent-stats";
    }
}
