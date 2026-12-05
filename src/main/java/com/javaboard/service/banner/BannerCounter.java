package com.javaboard.service.banner;

import com.javaboard.config.StorageTimeZone;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts banner impressions and clicks in memory and writes them to {@code banner_daily_stats} in batches, every
 * {@link BannerSettings#flushSeconds()} seconds and when the server stops, so a busy page costs no database write.
 * Counts not yet written are lost if the server dies; a failed write keeps them for the next batch. A visitor (IP)
 * clicking the same banner again on the same day is not counted again (remembered by this server, at most
 * {@value #MAX_REMEMBERED_CLICKS} clicks a day; past that every click counts). Days are dates of the storage time zone.
 */
@Component
public class BannerCounter {

    static final int MAX_REMEMBERED_CLICKS = 200_000;
    private static final Logger log = LoggerFactory.getLogger(BannerCounter.class);

    private record Key(Long bannerId, LocalDate day) {
    }

    private record Counts(long impressions, long clicks) {
        Counts plus(Counts other) {
            return new Counts(impressions + other.impressions, clicks + other.clicks);
        }
    }

    private final ConcurrentHashMap<Key, Counts> pending = new ConcurrentHashMap<>();
    private final Set<String> clickedToday = ConcurrentHashMap.newKeySet();
    private final BannerStatsWriter writer;
    private final BannerSettings settings;
    private final StorageTimeZone storageTimeZone;
    private final boolean scheduled;
    private volatile LocalDate clickDay;
    private volatile Instant lastFlush = Instant.now();

    public BannerCounter(BannerStatsWriter writer, BannerSettings settings, StorageTimeZone storageTimeZone,
                         @Value("${javaboard.banner.scheduled-flush:true}") boolean scheduled) {
        this.writer = writer;
        this.settings = settings;
        this.storageTimeZone = storageTimeZone;
        this.scheduled = scheduled;
    }

    void impression(Long bannerId) {
        pending.merge(new Key(bannerId, today()), new Counts(1, 0), Counts::plus);
    }

    /** Counts a click unless {@code visitor} already clicked this banner today; true when counted. */
    boolean click(Long bannerId, String visitor) {
        var day = today();
        if (!day.equals(clickDay)) {
            clickDay = day;
            clickedToday.clear();
        }
        if (clickedToday.size() < MAX_REMEMBERED_CLICKS && !clickedToday.add(bannerId + "|" + visitor)) {
            return false;
        }
        pending.merge(new Key(bannerId, day), new Counts(0, 1), Counts::plus);
        return true;
    }

    /** Runs every second and writes the counts once the configured interval has passed. */
    @Scheduled(fixedDelay = 1000, initialDelay = 1000)
    public void tick() {
        if (scheduled && Duration.between(lastFlush, Instant.now()).toSeconds() >= settings.flushSeconds()) {
            flush();
        }
    }

    /** Writes every count kept so far. */
    @PreDestroy
    public synchronized void flush() {
        lastFlush = Instant.now();
        for (var key : pending.keySet()) {
            var counts = pending.remove(key);
            if (counts == null) {
                continue;
            }
            try {
                if (!writer.add(key.bannerId(), key.day(), counts.impressions(), counts.clicks())) {
                    log.debug("Dropped the counts of deleted banner {}", key.bannerId());
                }
            } catch (RuntimeException exception) {
                pending.merge(key, counts, Counts::plus);
                log.warn("Could not write banner statistics, kept for the next batch: {}", exception.toString());
                return;
            }
        }
    }

    private LocalDate today() {
        return LocalDate.now(storageTimeZone.zone());
    }
}
