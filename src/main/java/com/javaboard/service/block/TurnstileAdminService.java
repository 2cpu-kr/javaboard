package com.javaboard.service.block;

import com.javaboard.dto.block.TurnstileRequest;
import com.javaboard.dto.block.TurnstileView;
import com.javaboard.dto.settings.SiteSettingUpdateRequest;
import com.javaboard.exception.BusinessException;
import com.javaboard.security.turnstile.TurnstilePlace;
import com.javaboard.security.turnstile.TurnstileSettings;
import com.javaboard.service.settings.SettingLines;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * The Cloudflare Turnstile part of the bot block screen (menu {@value BotBlockAdminService#MENU}). Each changed value
 * is saved through {@link SiteSettingService} (audited as {@code SITE_SETTING_UPDATE} with its key, never the value);
 * an empty secret key keeps the saved one. Switching it on needs both keys.
 */
@Service
public class TurnstileAdminService {

    public static final String KEYS_NEEDED = "사용하려면 사이트 키와 비밀 키를 입력하세요.";
    public static final String UNKNOWN_PLACE = "확인할 곳을 다시 고르세요.";

    private final TurnstileSettings settings;
    private final SiteSettingService siteSettings;

    public TurnstileAdminService(TurnstileSettings settings, SiteSettingService siteSettings) {
        this.settings = settings;
        this.siteSettings = siteSettings;
    }

    @Transactional(readOnly = true)
    public TurnstileView view() {
        return view(settings.enabled(), settings.siteKey(), settings.hasSecretKey(), settings.places(),
                settings.passHours(), SettingLines.join(settings.exemptAgents()));
    }

    @Transactional
    public TurnstileView update(TurnstileRequest request) {
        var siteKey = TurnstileSettings.key(request.siteKey()).orElseThrow(() ->
                new BusinessException(HttpStatus.BAD_REQUEST, "siteKey", TurnstileSettings.INVALID_KEY));
        var secret = request.secretKey() == null || request.secretKey().isBlank()
                || request.secretKey().equals(SiteSettingDefinition.SECRET_MASK) ? "" : request.secretKey();
        var newSecret = TurnstileSettings.key(secret).orElseThrow(() ->
                new BusinessException(HttpStatus.BAD_REQUEST, "secretKey", TurnstileSettings.INVALID_KEY));
        var places = places(request);
        if (request.passHours() < TurnstileSettings.MIN_HOURS || request.passHours() > TurnstileSettings.MAX_HOURS) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "passHours", TurnstileSettings.INVALID_HOURS);
        }
        var agents = TurnstileSettings.parseAgents(request.exemptAgents()).orElseThrow(() ->
                new BusinessException(HttpStatus.BAD_REQUEST, "exemptAgents", TurnstileSettings.INVALID_AGENTS));
        boolean hasSecret = !newSecret.isEmpty() || settings.hasSecretKey();
        if (request.enabled() && (siteKey.isEmpty() || !hasSecret)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "enabled", KEYS_NEEDED);
        }
        saveIfChanged(TurnstileSettings.SITE_KEY_KEY, settings.siteKey(), siteKey, "STRING");
        if (!newSecret.isEmpty()) {
            save(TurnstileSettings.SECRET_KEY_KEY, newSecret, SiteSettingDefinition.SECRET);
        }
        saveIfChanged(TurnstileSettings.PLACES_KEY, TurnstileSettings.joinPlaces(settings.places()),
                TurnstileSettings.joinPlaces(places), "STRING");
        saveIfChanged(TurnstileSettings.PASS_HOURS_KEY, String.valueOf(settings.passHours()),
                String.valueOf(request.passHours()), "NUMBER");
        saveIfChanged(TurnstileSettings.EXEMPT_AGENTS_KEY, SettingLines.join(settings.exemptAgents()),
                SettingLines.join(agents), "STRING");
        saveIfChanged(TurnstileSettings.ENABLED_KEY, String.valueOf(settings.enabled()),
                String.valueOf(request.enabled()), "BOOLEAN");
        return view(request.enabled(), siteKey, hasSecret, places, request.passHours(), SettingLines.join(agents));
    }

    private static Set<TurnstilePlace> places(TurnstileRequest request) {
        var places = EnumSet.noneOf(TurnstilePlace.class);
        for (var name : request.places()) {
            var place = Arrays.stream(TurnstilePlace.values())
                    .filter(candidate -> candidate.name().equals(name == null ? "" : name.toUpperCase(Locale.ROOT)))
                    .findFirst().orElseThrow(() -> new BusinessException(HttpStatus.BAD_REQUEST, "places", UNKNOWN_PLACE));
            places.add(place);
        }
        return places;
    }

    private void saveIfChanged(String key, String current, String value, String type) {
        if (!value.equals(current)) {
            save(key, value, type);
        }
    }

    private void save(String key, String value, String type) {
        siteSettings.updateSetting(new SiteSettingUpdateRequest(key, value, type, null));
    }

    private TurnstileView view(boolean enabled, String siteKey, boolean hasSecret, Set<TurnstilePlace> places, int hours,
                               String agents) {
        return new TurnstileView(enabled, siteKey, hasSecret, Arrays.stream(TurnstilePlace.values())
                .map(place -> new TurnstileView.Place(place.name(), place.label(), places.contains(place))).toList(),
                hours, agents, !settings.disabledOnServer() && enabled && !siteKey.isEmpty() && hasSecret,
                settings.disabledOnServer());
    }
}
