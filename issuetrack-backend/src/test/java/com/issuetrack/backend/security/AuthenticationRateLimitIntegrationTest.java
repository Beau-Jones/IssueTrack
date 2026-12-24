package com.issuetrack.backend.security;

import com.issuetrack.backend.user.UserRegistrationService;
import com.issuetrack.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "issuetrack.security.rate-limit.enabled=true",
        "issuetrack.security.rate-limit.login-per-account=2",
        "issuetrack.security.rate-limit.login-account-window-minutes=60",
        "issuetrack.security.rate-limit.login-global=3",
        "issuetrack.security.rate-limit.login-global-window-minutes=60",
        "issuetrack.security.rate-limit.registration-global=2",
        "issuetrack.security.rate-limit.registration-window-minutes=60"
})
@AutoConfigureMockMvc
@Transactional
class AuthenticationRateLimitIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRegistrationService registrationService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void loginEnforcesAccountAndGlobalRateLimits() throws Exception {

        registrationService.register(
                "rate-limit-first@example.com",
                "First User",
                "SecureTestPassword123!"
        );

        registrationService.register(
                "rate-limit-second@example.com",
                "Second User",
                "SecureTestPassword123!"
        );

        // Invalid attempts within the account allowance.
        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(csrf())
                            .param("email", "rate-limit-first@example.com")
                            .param("password", "IncorrectPassword123!"))
                    .andExpect(status().isUnauthorized());
        }

        // The account allowance is exhausted.
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("email", "RATE-LIMIT-FIRST@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.message")
                        .value("Too many requests. Please try again later."));

        // Another account can still authenticate.
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("email", "rate-limit-second@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isOk())
                .andExpect(authenticated()
                        .withUsername("rate-limit-second@example.com"));

        // The shared login allowance is now exhausted.
        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("email", "rate-limit-third@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER));

        // CSRF protection remains in place.
        mockMvc.perform(post("/api/auth/login")
                        .param("email", "rate-limit-third@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isForbidden());

        // Other endpoints remain unaffected.
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk());
    }

    @Test
    void registrationRejectsRequestsAfterRateLimit() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "registration-first@example.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "registration-second@example.com")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registrationBody(
                                "registration-third@example.com")))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.message")
                        .value("Too many requests. Please try again later."));

        // The rejected request must not create a database record.
        assertFalse(userRepository.existsByEmail(
                "registration-third@example.com"
        ));
    }

    private String registrationBody(String email) {
        return """
                {
                    "email": "%s",
                    "displayName": "Rate Limit Test",
                    "password": "SecureTestPassword123!"
                }
                """.formatted(email);
    }
}