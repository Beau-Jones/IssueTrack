
package com.issuetrack.backend.security;

import com.issuetrack.backend.user.UserRegistrationService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LoginIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRegistrationService registrationService;

    @Test
    void loginAuthenticatesRegisteredUser() throws Exception {

        // Create a user in our test database.
        registrationService.register(
                "login-test@example.com",
                "Login Test",
                "SecureTestPassword123!"
        );

        // Request a CSRF token, just like our frontend will.
        MvcResult csrfResult = mockMvc.perform(
                        get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andReturn();

        String responseBody =
                csrfResult.getResponse().getContentAsString();

        String csrfToken =
                JsonPath.read(responseBody, "$.token");

        String headerName =
                JsonPath.read(responseBody, "$.headerName");

        MockHttpSession session = (MockHttpSession)
                csrfResult.getRequest().getSession(false);

        // Log in using the same session and CSRF token.
        mockMvc.perform(post("/api/auth/login")
                        .session(session)
                        .header(headerName, csrfToken)
                        .contentType(
                                MediaType.APPLICATION_FORM_URLENCODED)
                        .param("email", "login-test@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Login successful"))
                .andExpect(authenticated()
                        .withUsername("login-test@example.com"));

        // Make another request without providing credentials.
        // The existing session should identify the user.
        mockMvc.perform(get("/api/auth/csrf")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(authenticated()
                        .withUsername("login-test@example.com"));

        // An authenticated session can access protected endpoints.
        mockMvc.perform(get("/api/auth/me")
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value("login-test@example.com"));


        // Log out using the authenticated session.
        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Logout successful"));

        // Logout should invalidate the existing session.
        assertTrue(session.isInvalid());
    }

    @Test
    void loginRejectsIncorrectPassword() throws Exception {

        registrationService.register(
                "wrong-password@example.com",
                "Test User",
                "CorrectPassword123!"
        );

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .param("email", "wrong-password@example.com")
                        .param("password", "IncorrectPassword123!"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Invalid email or password"));
    }

    @Test
    void loginRejectsMissingCsrfToken() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .param("email", "anyone@example.com")
                        .param("password", "SomePassword123!"))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpointRejectsUnauthenticatedUser() throws Exception {

        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Authentication required"));
    }

}
