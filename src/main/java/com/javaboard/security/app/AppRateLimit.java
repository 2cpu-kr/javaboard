package com.javaboard.security.app;

import com.javaboard.repository.settings.SiteSettingRepository;
import com.javaboard.security.DatabaseUserPrincipal;
import com.javaboard.security.SecurityProblemWriter;
import com.javaboard.security.WindowedCounter;
import com.javaboard.service.posting.RateRule;
import com.javaboard.service.settings.CachedSetting;
import com.javaboard.service.settings.SiteSettingChangedEvent;
import com.javaboard.service.settings.SiteSettingDefinition;
import com.javaboard.service.settings.SiteSettingDefinitions;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * How many member app requests ({@code /api/v1/**}) one member, or one address when not signed in, may make (settings
 * group "앱"), so an app driven by a script cannot flood the server: {@link #ALL_KEY} counts every request,
 * {@link #WRITE_KEY} only the ones that change something (POST, PUT, PATCH, DELETE); each is "기간 개수" rules, one per
 * line (e.g. "1분 120"), empty for no limit. Going over refuses every request of that member or address for
 * {@link #BLOCK_KEY} minutes (0: only until the window that went over ends) with 429, {@code Retry-After} and
 * {@code retryAfterSeconds}. Signed-in members are counted by account, not address, since many phones share one
 * mobile network address. Counted in memory per server instance, like the sign-in limits. The app information
 * ({@link AppGate#INFO}) is not counted. Tests start without limits ({@code javaboard.app.default-rate-limits=false}).
 */
@Component
public class AppRateLimit implements SiteSettingDefinitions {

    public static final String ALL_KEY = "app.rate_limits";
    public static final String WRITE_KEY = "app.write_rate_limits";
    public static final String BLOCK_KEY = "app.rate_block_minutes";
    public static final String DEFAULT_ALL = "1분 120\n1시간 3000";
    public static final String DEFAULT_WRITE = "1분 20\n1시간 300";
    static final int DEFAULT_BLOCK_MINUTES = 5;
    static final String TOO_MANY = "요청이 너무 많습니다. 잠시 후 다시 시도하세요.";

    private static final int MAX_TRACKED = 50_000;
    private static final Set<String> READS = Set.of("GET", "HEAD", "OPTIONS");

    /** One kind of limit: its rules and a counter per window. */
    private final class Limit {
        private final CachedSetting<List<RateRule>> rules;
        private final ConcurrentHashMap<Duration, WindowedCounter> counters = new ConcurrentHashMap<>();

        Limit(SiteSettingRepository repository, String key, String defaultRules, Duration cacheTtl) {
            this.rules = new CachedSetting<>(repository, key, RateRule::parse, RateRule.parse(defaultRules).orElseThrow(),
                    cacheTtl);
        }

        /** Counts the request; how long until the client may try again when it went over. */
        Optional<Duration> count(String client) {
            var active = rules.get();
            counters.keySet().retainAll(active.stream().map(RateRule::window).collect(Collectors.toSet()));
            Duration wait = null;
            for (var rule : active) {
                var counter = counters.computeIfAbsent(rule.window(), window -> new WindowedCounter(window, MAX_TRACKED, clock));
                if (counter.increment(client) > rule.max()) {
                    var remaining = counter.remaining(client);
                    wait = wait == null || remaining.compareTo(wait) > 0 ? remaining : wait;
                }
            }
            return Optional.ofNullable(wait);
        }
    }

    private final String defaultAll;
    private final String defaultWrite;
    private final Limit all;
    private final Limit write;
    private final CachedSetting<Integer> blockMinutes;
    private final SecurityProblemWriter problems;
    private final Clock clock;
    /** Members and addresses refused until the time given. */
    private final ConcurrentHashMap<String, Instant> blocked = new ConcurrentHashMap<>();

    @Autowired
    public AppRateLimit(SiteSettingRepository repository, SecurityProblemWriter problems,
                        @Value("${javaboard.app.default-rate-limits:true}") boolean defaultLimits,
                        @Value("${javaboard.app.settings-cache-ttl:30s}") Duration cacheTtl) {
        this(repository, problems, defaultLimits ? DEFAULT_ALL : "", defaultLimits ? DEFAULT_WRITE : "", cacheTtl,
                Clock.systemUTC());
    }

    AppRateLimit(SiteSettingRepository repository, SecurityProblemWriter problems, String defaultAll, String defaultWrite,
                 Duration cacheTtl, Clock clock) {
        this.defaultAll = defaultAll;
        this.defaultWrite = defaultWrite;
        this.problems = problems;
        this.clock = clock;
        this.all = new Limit(repository, ALL_KEY, defaultAll, cacheTtl);
        this.write = new Limit(repository, WRITE_KEY, defaultWrite, cacheTtl);
        this.blockMinutes = new CachedSetting<>(repository, BLOCK_KEY,
                value -> Optional.of(SiteSettingDefinition.clampedNumber(value, 0, 1440, DEFAULT_BLOCK_MINUTES)),
                DEFAULT_BLOCK_MINUTES, cacheTtl);
    }

    @Override
    public String settingGroup() {
        return "앱";
    }

    @Override
    public List<SiteSettingDefinition> siteSettings() {
        return List.of(
                rules(ALL_KEY, defaultAll, "앱 요청 한도(한 줄에 '기간 개수', 예: 1분 120): 로그인한 회원은 계정마다, 아니면 IP마다 모든 앱 요청을 셉니다. 비우면 제한 없음"),
                rules(WRITE_KEY, defaultWrite, "앱 쓰기 요청 한도(한 줄에 '기간 개수', 예: 1분 20): 글·댓글·쪽지·추천·가입처럼 무언가 바꾸는 요청만 셉니다. 비우면 제한 없음"),
                SiteSettingDefinition.number(BLOCK_KEY, DEFAULT_BLOCK_MINUTES, 0, 1440,
                        "앱 요청 한도를 넘으면 막는 시간(분, 0~1440): 그동안 그 회원(또는 IP)의 모든 앱 요청을 거절합니다. 0이면 넘은 기간이 끝날 때까지만",
                        "막는 시간은 0~1440 사이의 정수여야 합니다."));
    }

    private static SiteSettingDefinition rules(String key, String defaultRules, String description) {
        return new SiteSettingDefinition(key, "STRING", defaultRules, description,
                value -> RateRule.parse(value).map(RateRule::join), RateRule.INVALID);
    }

    /** Runs after the token check, so a signed-in member is counted by account. */
    public OncePerRequestFilter filter() {
        return new OncePerRequestFilter() {
            @Override
            protected boolean shouldNotFilter(HttpServletRequest request) {
                return AppGate.INFO.equals(request.getRequestURI().substring(request.getContextPath().length()));
            }

            @Override
            protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                    throws ServletException, IOException {
                var wait = check(client(request), !READS.contains(request.getMethod()));
                if (wait.isPresent()) {
                    long seconds = Math.max(1, (wait.get().toMillis() + 999) / 1000);
                    response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(seconds));
                    problems.write(request, response, HttpStatus.TOO_MANY_REQUESTS, TOO_MANY,
                            Map.of("retryAfterSeconds", seconds));
                    return;
                }
                chain.doFilter(request, response);
            }
        };
    }

    /** Counts one request of the client; how long it must wait when refused. */
    Optional<Duration> check(String client, boolean changes) {
        var now = clock.instant();
        var until = blocked.get(client);
        if (until != null) {
            if (now.isBefore(until)) {
                return Optional.of(Duration.between(now, until));
            }
            blocked.remove(client, until);
        }
        var over = all.count(client);
        if (changes) {
            var writeOver = write.count(client);
            if (writeOver.isPresent() && (over.isEmpty() || writeOver.get().compareTo(over.get()) > 0)) {
                over = writeOver;
            }
        }
        if (over.isEmpty()) {
            return over;
        }
        int minutes = blockMinutes.get();
        if (minutes == 0) {
            return over;
        }
        if (blocked.size() >= MAX_TRACKED) {
            blocked.values().removeIf(time -> !now.isBefore(time));
        }
        var block = Duration.ofMinutes(minutes);
        blocked.put(client, now.plus(block));
        return Optional.of(block);
    }

    /** The signed-in member's account, otherwise the address. */
    private static String client(HttpServletRequest request) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof DatabaseUserPrincipal principal) {
            return "member:" + principal.getUserId();
        }
        return "ip:" + request.getRemoteAddr();
    }

    @TransactionalEventListener
    public void onSaved(SiteSettingChangedEvent event) {
        switch (event.key()) {
            case ALL_KEY -> all.rules.evict();
            case WRITE_KEY -> write.rules.evict();
            case BLOCK_KEY -> blockMinutes.evict();
            default -> {
            }
        }
    }
}
