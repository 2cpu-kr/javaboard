package com.javaboard.controller.admin.audit;

import com.javaboard.domain.audit.AuditAction;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuditActionBadgesTest {

    private final AuditActionBadges badges = new AuditActionBadges();

    @Test
    void everyAuditActionHasItsOwnBadgeColor() {
        for (var action : AuditAction.values()) {
            assertThat(badges.classesFor(action.name())).as(action.name()).isNotEqualTo(AuditActionBadges.OTHER);
        }
    }

    @Test
    void unknownOrMissingActionsGetTheNeutralColor() {
        assertThat(badges.classesFor("SETTING_DELETE")).isEqualTo(AuditActionBadges.OTHER);
        assertThat(badges.classesFor(null)).isEqualTo(AuditActionBadges.OTHER);
    }
}
