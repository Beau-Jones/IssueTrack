
package com.issuetrack.backend.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RegistrationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void registrationCreatesUserWithHashedPassword() throws Exception {

        String requestJson = """
                {
                    "email": "integration-test@example.com",
                    "displayName": "Test User",
                    "password": "SecureTestPassword123!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email")
                        .value("integration-test@example.com"))
                .andExpect(jsonPath("$.displayName")
                        .value("Test User"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        User savedUser = userRepository
                .findByEmail("integration-test@example.com")
                .orElseThrow();

        assertNotEquals(
                "SecureTestPassword123!",
                savedUser.getPasswordHash()
        );

        assertTrue(passwordEncoder.matches(
                "SecureTestPassword123!",
                savedUser.getPasswordHash()
        ));
    }


    @Test
    void registrationRejectsInvalidInput() throws Exception {

        String requestJson = """
            {
                "email": "not-an-email",
                "displayName": "",
                "password": "short"
            }
            """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.displayName").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }


    @Test
    void registrationRejectsDuplicateEmail() throws Exception {

        String requestJson = """
            {
                "email": "duplicate-test@example.com",
                "displayName": "Test User",
                "password": "SecureTestPassword123!"
            }
            """;

        long initialCount = userRepository.count();

        // First registration should succeed
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated());

        // Second registration should fail
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email")
                        .value("Email is already registered"));

        // Only one user should have been created
        assertEquals(initialCount + 1, userRepository.count());
    }


    @Test
    void registrationRejectsOversizedPassword() throws Exception {

        String requestJson = """
            {
                "email": "long-password@example.com",
                "displayName": "Test User",
                "password": "%s"
            }
            """.formatted("A".repeat(73));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .value("Password is too long. Please use a shorter password."));

        assertFalse(userRepository
                .existsByEmail("long-password@example.com"));
    }
}
