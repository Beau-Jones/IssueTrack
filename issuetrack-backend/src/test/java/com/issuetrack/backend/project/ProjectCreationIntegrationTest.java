
package com.issuetrack.backend.project;

import com.issuetrack.backend.user.UserRegistrationService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProjectCreationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRegistrationService registrationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void authenticatedUserCreatesProjectAndBecomesOwner()
            throws Exception {

        // Arrange: create a registered user.
        registrationService.register(
                "project-owner@example.com",
                "Project Owner",
                "SecureTestPassword123!"
        );

        // Log in and establish an authenticated session.
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/auth/login")
                        .session(session)
                        .with(csrf())
                        .param("email", "project-owner@example.com")
                        .param("password", "SecureTestPassword123!"))
                .andExpect(status().isOk());

        // Act: create a project using the authenticated session.
        String requestJson = """
                {
                    "name": "My First Project",
                    "description": "Testing project creation"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/projects")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name")
                        .value("My First Project"))
                .andExpect(jsonPath("$.description")
                        .value("Testing project creation"))
                .andReturn();

        // Extract the new project's database ID.
        Number projectId = JsonPath.read(
                result.getResponse().getContentAsString(),
                "$.id"
        );

        // Assert: verify that the project exists in PostgreSQL.
        Integer projectCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM projects WHERE id = ?",
                Integer.class,
                projectId.longValue()
        );

        assertEquals(1, projectCount);

        // Assert: verify Alice is the project's OWNER.
        String ownerEmail = jdbcTemplate.queryForObject(
                """
                SELECT u.email
                FROM project_memberships pm
                JOIN users u ON pm.user_id = u.id
                WHERE pm.project_id = ?
                  AND pm.role = 'OWNER'
                """,
                String.class,
                projectId.longValue()
        );

        assertEquals("project-owner@example.com", ownerEmail);
    }

    @Test
    void unauthenticatedUserCannotCreateProject() throws Exception {

        String requestJson = """
            {
                "name": "Unauthorized Project",
                "description": "Should not be created"
            }
            """;

        mockMvc.perform(post("/api/projects")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isUnauthorized());

    }

    @Test
    void projectCreationRequiresCsrfToken() throws Exception {

        String requestJson = """
            {
                "name": "Unprotected Project",
                "description": "Should not be created"
            }
            """;

        mockMvc.perform(post("/api/projects")
                        .with(user("project-owner@example.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isForbidden());

    }

    @Test
    void projectCreationRejectsInvalidName() throws Exception {

        String requestJson = """
            {
                "name": "",
                "description": "A project without a name"
            }
            """;

        mockMvc.perform(post("/api/projects")
                        .with(user("project-owner@example.com"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.name").exists());

    }
}
