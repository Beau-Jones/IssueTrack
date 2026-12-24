package com.issuetrack.backend.security;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;

@Service
public class AuthenticationRateLimiter {

    private final Bucket globalLoginBucket;
    private final Bucket globalRegistrationBucket;
    private final LoadingCache<String, Bucket> accountLoginBuckets;

    public AuthenticationRateLimiter(
            @Value("${issuetrack.security.rate-limit.login-per-account:5}")
            long loginPerAccount,

            @Value("${issuetrack.security.rate-limit.login-account-window-minutes:5}")
            long accountWindowMinutes,

            @Value("${issuetrack.security.rate-limit.login-global:30}")
            long globalLoginLimit,

            @Value("${issuetrack.security.rate-limit.login-global-window-minutes:1}")
            long globalLoginWindowMinutes,

            @Value("${issuetrack.security.rate-limit.registration-global:5}")
            long registrationLimit,

            @Value("${issuetrack.security.rate-limit.registration-window-minutes:5}")
            long registrationWindowMinutes
    ) {
        Duration accountWindow =
                Duration.ofMinutes(accountWindowMinutes);

        globalLoginBucket = createBucket(
                globalLoginLimit,
                Duration.ofMinutes(globalLoginWindowMinutes)
        );

        globalRegistrationBucket = createBucket(
                registrationLimit,
                Duration.ofMinutes(registrationWindowMinutes)
        );

        accountLoginBuckets = Caffeine.newBuilder()
                .maximumSize(10_000)
                .expireAfterAccess(accountWindow.multipliedBy(2))
                .build(email -> createBucket(
                        loginPerAccount,
                        accountWindow
                ));
    }

    public Decision checkLogin(String email) {
        Decision globalDecision = consume(globalLoginBucket);

        if (!globalDecision.allowed()) {
            return globalDecision;
        }

        Bucket accountBucket =
                accountLoginBuckets.get(normalizeEmail(email));

        Decision accountDecision = consume(accountBucket);

        if (!accountDecision.allowed()) {
            globalLoginBucket.addTokens(1);
        }

        return accountDecision;
    }

    public Decision checkRegistration() {
        return consume(globalRegistrationBucket);
    }

    private static Bucket createBucket(
            long capacity,
            Duration period) {

        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(capacity)
                        .refillGreedy(capacity, period))
                .build();
    }

    private static Decision consume(Bucket bucket) {
        ConsumptionProbe probe =
                bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            return new Decision(true, 0);
        }

        long retryAfterSeconds = Math.max(
                1,
                Math.ceilDiv(
                        probe.getNanosToWaitForRefill(),
                        1_000_000_000L
                )
        );

        return new Decision(false, retryAfterSeconds);
    }

    private static String normalizeEmail(String email) {
        String normalized = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        return normalized.length() <= 320 ? normalized : "";
    }

    public record Decision(
            boolean allowed,
            long retryAfterSeconds
    ) {
    }
}