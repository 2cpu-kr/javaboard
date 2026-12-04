package com.javaboard.initializer.settings;

import com.javaboard.domain.settings.SiteSetting;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.AdminListSettings;
import com.javaboard.service.settings.ServiceTimeZone;
import com.javaboard.service.settings.SiteLanguage;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SiteSettingInitializer implements ApplicationRunner {

    private final SiteSettingRepository repository;
    private final EntityManager entityManager;

    public SiteSettingInitializer(SiteSettingRepository repository, EntityManager entityManager) {
        this.repository = repository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        insertIfMissing("site.title", "Javaboard", "STRING", "사이트 제목");
        insertIfMissing("site.description", "커뮤니티 게시판", "STRING", "사이트 설명");
        insertIfMissing("point.enabled", "false", "BOOLEAN", "포인트 시스템 사용 여부");
        insertIfMissing("analytics.script", "", "STRING", "방문자 분석 스크립트");
        insertIfMissing(AdminListSettings.PAGE_SIZE_KEY, String.valueOf(AdminListSettings.DEFAULT_PAGE_SIZE), "NUMBER",
                "관리자 화면 목록 한 페이지당 건수 (1~100)");
        insertIfMissing(ServiceTimeZone.KEY, ServiceTimeZone.DEFAULT.getId(), "STRING",
                "서비스 시간대: 화면에 보이는 시각의 기준 (예: Asia/Seoul, UTC)");
        insertIfMissing(SiteLanguage.KEY, SiteLanguage.DEFAULT, "STRING",
                "문서 언어: 모든 페이지의 html lang 값 (예: ko, en, en-US)");
    }

    private void insertIfMissing(String key, String value, String type, String description) {
        if (!repository.existsById(key)) {
            // The key is assigned; persist explicitly so seeding never merges into an existing row.
            entityManager.persist(new SiteSetting(key, value, type, description));
        }
    }
}
