package com.javaboard.service.audit;

import com.javaboard.repository.audit.AdminAccessLogRepository;
import com.javaboard.security.CurrentAdmin;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.DisplayTime;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminAccessLogServiceTotalTest {

    private final AdminAccessLogRepository repository = mock(AdminAccessLogRepository.class);
    private final AdminListSettings listSettings = mock(AdminListSettings.class);
    private final AdminAccessLogService service = new AdminAccessLogService(repository, mock(CurrentAdmin.class),
            listSettings, mock(EntityManager.class), Duration.ofSeconds(30), mock(DisplayTime.class));

    @Test
    void pagesReuseTheTotalInsteadOfCountingTheTableEachTime() {
        when(listSettings.pageSize()).thenReturn(20);
        when(repository.count()).thenReturn(45L);
        when(repository.findPageContentBy(any(Pageable.class))).thenReturn(List.of());

        assertThat(service.findPage(1).getTotalPages()).isEqualTo(3);
        assertThat(service.findPage(2).getTotalElements()).isEqualTo(45);
        assertThat(service.countAll()).isEqualTo(45);
        verify(repository, times(1)).count();
    }
}
