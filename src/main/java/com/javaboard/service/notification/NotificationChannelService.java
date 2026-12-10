package com.javaboard.service.notification;

import com.javaboard.domain.notification.NotificationChannel;
import com.javaboard.domain.notification.NotificationChannelSetting;
import com.javaboard.repository.notification.NotificationChannelSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Which ways of being told about new notifications a member wants ({@link NotificationChannel}); notifications
 * themselves are always kept. A channel without a saved choice is on.
 */
@Service
public class NotificationChannelService {

    private final NotificationChannelSettingRepository settings;

    public NotificationChannelService(NotificationChannelSettingRepository settings) {
        this.settings = settings;
    }

    /** Every channel and whether it is on, in declaration order. */
    @Transactional(readOnly = true)
    public Map<NotificationChannel, Boolean> choices(Long memberId) {
        var saved = new EnumMap<NotificationChannel, Boolean>(NotificationChannel.class);
        settings.findOf(memberId).forEach(setting -> saved.put(setting.getChannel(), setting.isEnabled()));
        var choices = new LinkedHashMap<NotificationChannel, Boolean>();
        Arrays.stream(NotificationChannel.values()).forEach(channel -> choices.put(channel, saved.getOrDefault(channel, true)));
        return choices;
    }

    @Transactional(readOnly = true)
    public boolean isOn(Long memberId, NotificationChannel channel) {
        return settings.findById(new NotificationChannelSetting.Key(memberId, channel))
                .map(NotificationChannelSetting::isEnabled).orElse(true);
    }

    /** Switches on exactly the given channels and off the others. */
    @Transactional
    public void choose(Long memberId, Set<NotificationChannel> on) {
        for (var channel : NotificationChannel.values()) {
            set(memberId, channel, on.contains(channel));
        }
    }

    /** Switches one channel on or off (e.g. app push from the app). */
    @Transactional
    public void set(Long memberId, NotificationChannel channel, boolean enabled) {
        settings.findById(new NotificationChannelSetting.Key(memberId, channel)).ifPresentOrElse(
                setting -> setting.change(enabled),
                () -> settings.save(new NotificationChannelSetting(memberId, channel, enabled)));
    }
}
