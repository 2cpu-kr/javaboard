package com.javaboard.service.message;

import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.settings.CachedSetting;
import com.javaboard.service.settings.SiteSettingChangedEvent;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * How many messages a member may send in 24 hours ({@value #DAILY_LIMIT_KEY}; a message to several members counts
 * once per receiver), so an account cannot be used to flood members. Edited on the site settings screen.
 */
@Component
public class MessageSettings implements SiteSettingDefinitions {

    public static final String DAILY_LIMIT_KEY = "message.daily_send_limit";
    static final int DEFAULT_DAILY_LIMIT = 100;
    static final int MIN_DAILY_LIMIT = 1;
    static final int MAX_DAILY_LIMIT = 10_000;

    private final CachedSetting<Integer> dailyLimit;

    public MessageSettings(SiteSettingRepository repository,
                           @Value("${javaboard.message.settings-cache-ttl:60s}") Duration cacheTtl) {
        this.dailyLimit = new CachedSetting<>(repository, DAILY_LIMIT_KEY,
                value -> Optional.of(SiteSettingDefinition.clampedNumber(value, MIN_DAILY_LIMIT, MAX_DAILY_LIMIT,
                        DEFAULT_DAILY_LIMIT)), DEFAULT_DAILY_LIMIT, cacheTtl);
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(SiteSettingDefinition.number(DAILY_LIMIT_KEY, DEFAULT_DAILY_LIMIT, MIN_DAILY_LIMIT, MAX_DAILY_LIMIT,
                "회원 한 명이 24시간 동안 보낼 수 있는 쪽지 수(받는 사람마다 1통, " + MIN_DAILY_LIMIT + "~" + MAX_DAILY_LIMIT + ")",
                "쪽지 하루 발송 한도는 " + MIN_DAILY_LIMIT + "~" + MAX_DAILY_LIMIT + " 사이의 정수여야 합니다."));
    }

    @Transactional(readOnly = true)
    public int dailyLimit() {
        return dailyLimit.get();
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        if (DAILY_LIMIT_KEY.equals(event.key())) {
            dailyLimit.evict();
        }
    }
}
