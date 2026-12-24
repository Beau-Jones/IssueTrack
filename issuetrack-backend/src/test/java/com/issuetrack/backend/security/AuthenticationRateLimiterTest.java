package com.issuetrack.backend.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationRateLimiterTest {

    @Test
    void limitsRepeatedAttemptsForSameNormalizedEmail() {
        AuthenticationRateLimiter limiter =
                new AuthenticationRateLimiter(2, 60, 10, 60, 5, 60);

        assertTrue(limiter.checkLogin("user@example.com").allowed());
        assertTrue(limiter.checkLogin(" USER@example.com ").allowed());

        var decision = limiter.checkLogin("user@example.com");

        assertFalse(decision.allowed());
        assertTrue(decision.retryAfterSeconds() > 0);
    }

    @Test
    void limitsGlobalLoginAttemptsAcrossDifferentAccounts() {
        AuthenticationRateLimiter limiter =
                new AuthenticationRateLimiter(5, 60, 2, 60, 5, 60);

        assertTrue(limiter.checkLogin("first@example.com").allowed());
        assertTrue(limiter.checkLogin("second@example.com").allowed());

        var decision = limiter.checkLogin("third@example.com");

        assertFalse(decision.allowed());
        assertTrue(decision.retryAfterSeconds() > 0);
    }

    @Test
    void accountRejectionDoesNotExhaustGlobalAllowance() {
        AuthenticationRateLimiter limiter =
                new AuthenticationRateLimiter(1, 60, 2, 60, 5, 60);

        assertTrue(limiter.checkLogin("first@example.com").allowed());
        assertFalse(limiter.checkLogin("first@example.com").allowed());

        assertTrue(limiter.checkLogin("second@example.com").allowed());
        assertFalse(limiter.checkLogin("third@example.com").allowed());
    }

    @Test
    void registrationAllowanceIsIndependentFromLogin() {
        AuthenticationRateLimiter limiter =
                new AuthenticationRateLimiter(5, 60, 1, 60, 2, 60);

        assertTrue(limiter.checkLogin("user@example.com").allowed());
        assertFalse(limiter.checkLogin("other@example.com").allowed());

        assertTrue(limiter.checkRegistration().allowed());
        assertTrue(limiter.checkRegistration().allowed());

        var decision = limiter.checkRegistration();

        assertFalse(decision.allowed());
        assertTrue(decision.retryAfterSeconds() > 0);
    }
}