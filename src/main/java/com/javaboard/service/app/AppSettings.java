package com.javaboard.service.app;

import com.javaboard.dto.app.AppInfoView;
import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.service.policy.PolicyDocuments;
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
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The member app's settings ({@code app.*}), one group "앱" on the settings screen: how long a sign-in lasts, the
 * oldest version that may still connect, a maintenance notice and the store links. Read through a short cache
 * ({@code javaboard.app.settings-cache-ttl}); a saved value applies at once on the server that saved it.
 */
@Component
public class AppSettings implements SiteSettingDefinitions {

    public static final String ACCESS_MINUTES_KEY = "app.access_token_minutes";
    public static final String KEEP_DAYS_KEY = "app.login_keep_days";
    public static final String MIN_VERSION_KEY = "app.min_version";
    public static final String LATEST_VERSION_KEY = "app.latest_version";
    public static final String MAINTENANCE_KEY = "app.maintenance";
    public static final String MAINTENANCE_MESSAGE_KEY = "app.maintenance_message";
    public static final String ANDROID_STORE_KEY = "app.android_store_url";
    public static final String IOS_STORE_KEY = "app.ios_store_url";

    static final String DEFAULT_MAINTENANCE_MESSAGE = "서비스 점검 중입니다. 잠시 후 다시 이용해 주세요.";

    /** What the app reads at start and when a request is refused. */
    public record Current(Duration accessTokenLifetime, Duration loginKeep, Optional<AppVersion> minVersion,
                          Optional<AppVersion> latestVersion, boolean maintenance, String maintenanceMessage,
                          String androidStoreUrl, String iosStoreUrl) {
    }

    private final Map<String, CachedSetting<String>> values;

    public AppSettings(SiteSettingRepository repository,
                       @Value("${javaboard.app.settings-cache-ttl:30s}") Duration cacheTtl) {
        this.values = Stream.of(ACCESS_MINUTES_KEY, KEEP_DAYS_KEY, MIN_VERSION_KEY, LATEST_VERSION_KEY, MAINTENANCE_KEY,
                        MAINTENANCE_MESSAGE_KEY, ANDROID_STORE_KEY, IOS_STORE_KEY)
                .collect(Collectors.toMap(Function.identity(),
                        key -> new CachedSetting<>(repository, key, Optional::ofNullable, "", cacheTtl)));
    }

    @Override
    public String settingGroup() {
        return "앱";
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(
                SiteSettingDefinition.number(KEEP_DAYS_KEY, 30, 1, 365,
                        "앱 로그인 유지 기간(일, 1~365): 이 기간 동안 앱을 쓰지 않으면 다시 로그인합니다. 앱을 쓸 때마다 다시 이 기간만큼 늘어납니다",
                        "앱 로그인 유지 기간은 1~365 사이의 정수여야 합니다."),
                SiteSettingDefinition.number(ACCESS_MINUTES_KEY, 30, 5, 1440,
                        "앱 접근 토큰 유효 시간(분, 5~1440): 지나면 앱이 로그인 유지 토큰으로 자동으로 새로 받습니다",
                        "앱 접근 토큰 유효 시간은 5~1440 사이의 정수여야 합니다."),
                version(MIN_VERSION_KEY, "앱 최소 버전(예: 1.2.0): 이보다 낮은 버전은 업데이트해야 쓸 수 있습니다. 비우면 제한 없음"),
                version(LATEST_VERSION_KEY, "앱 최신 버전(예: 1.3.0): 이보다 낮으면 앱이 업데이트를 권합니다. 비우면 안내 없음"),
                SiteSettingDefinition.bool(MAINTENANCE_KEY, false, "앱 점검 중: 켜면 앱에 점검 안내를 보여 주고 다른 기능은 쓰지 못합니다"),
                SiteSettingDefinition.text(MAINTENANCE_MESSAGE_KEY, DEFAULT_MAINTENANCE_MESSAGE, "앱 점검 안내문"),
                SiteSettingDefinition.text(ANDROID_STORE_KEY, "", "안드로이드 앱 업데이트 주소(Play 스토어)"),
                SiteSettingDefinition.text(IOS_STORE_KEY, "", "iOS 앱 업데이트 주소(App Store)"));
    }

    private static SiteSettingDefinition version(String key, String description) {
        return new SiteSettingDefinition(key, "STRING", "", description, AppVersion::normalizeSetting,
                "버전은 1.2.0처럼 숫자와 점으로 입력하거나 비워 두세요.");
    }

    @Transactional(readOnly = true)
    public Current current() {
        var message = text(MAINTENANCE_MESSAGE_KEY);
        return new Current(Duration.ofMinutes(number(ACCESS_MINUTES_KEY, 5, 1440, 30)),
                Duration.ofDays(number(KEEP_DAYS_KEY, 1, 365, 30)),
                AppVersion.parse(text(MIN_VERSION_KEY)), AppVersion.parse(text(LATEST_VERSION_KEY)),
                "true".equalsIgnoreCase(text(MAINTENANCE_KEY).strip()),
                message.isBlank() ? DEFAULT_MAINTENANCE_MESSAGE : message,
                text(ANDROID_STORE_KEY).strip(), text(IOS_STORE_KEY).strip());
    }

    /** What the app reads at start; {@code appVersion} is the version it says it is (may be missing). */
    @Transactional(readOnly = true)
    public AppInfoView info(String appVersion) {
        var current = current();
        var version = AppVersion.parse(appVersion);
        return new AppInfoView(current.minVersion().map(AppVersion::toString).orElse(null),
                current.latestVersion().map(AppVersion::toString).orElse(null),
                AppVersion.olderThan(version, current.minVersion()), AppVersion.olderThan(version, current.latestVersion()),
                current.maintenance(), current.maintenance() ? current.maintenanceMessage() : null,
                current.androidStoreUrl(), current.iosStoreUrl(),
                "/policies/" + PolicyDocuments.TERMS, "/policies/" + PolicyDocuments.PRIVACY);
    }

    private String text(String key) {
        return values.get(key).get();
    }

    private int number(String key, int min, int max, int fallback) {
        return SiteSettingDefinition.clampedNumber(text(key), min, max, fallback);
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        var value = values.get(event.key());
        if (value != null) {
            value.evict();
        }
    }
}
