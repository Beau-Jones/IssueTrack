
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectCreationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueCreationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueRepository issueRepository;

    @Test
    void memberCanCreateIssue() throws Exception {
        String email = "creator-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Website Redesign", "Website work", email
        );

        String json = """
                {
                    "title": "Fix login redirect",
                    "description": "Users land on the wrong page"
                }
                """;

        mockMvc.perform(post("/api/projects/{id}/issues", project.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.projectId")
                        .value(project.getId().intValue()))
                .andExpect(jsonPath("$.title")
                        .value("Fix login redirect"))
                .andExpect(jsonPath("$.description")
                        .value("Users land on the wrong page"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.createdBy").value(email))
                .andExpect(jsonPath("$.createdAt").exists());

        List<Issue> savedIssues =
                issueRepository.findByProject_IdOrderByIdDesc(project.getId());

        assertEquals(1, savedIssues.size());
        assertEquals("Fix login redirect", savedIssues.get(0).getTitle());
        assertEquals(IssueStatus.TODO, savedIssues.get(0).getStatus());
        assertEquals(IssuePriority.MEDIUM, savedIssues.get(0).getPriority());
    }

    @Test
    void nonMemberCannotCreateIssue() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        Project project = projectCreationService.createProject(
                "Alice Project", "Private work", alice
        );

        mockMvc.perform(post("/api/projects/{id}/issues", project.getId())
                        .with(user(bob))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Unauthorized issue"
                                }
                                """))
                .andExpect(status().isNotFound());

        assertEquals(0, issueRepository
                .findByProject_IdOrderByIdDesc(project.getId()).size());
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        String email = "invalid-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Validation Project", null, email
        );

        mockMvc.perform(post("/api/projects/{id}/issues", project.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "   "
                                }
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(0, issueRepository
                .findByProject_IdOrderByIdDesc(project.getId()).size());
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String email = "csrf-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "CSRF Project", null, email
        );

        mockMvc.perform(post("/api/projects/{id}/issues", project.getId())
                        .with(user(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Test issue"
                                }
                                """))
                .andExpect(status().isForbidden());

        assertEquals(0, issueRepository
                .findByProject_IdOrderByIdDesc(project.getId()).size());
    }

    @Test
    void unauthenticatedUserCannotCreateIssue() throws Exception {
        mockMvc.perform(post("/api/projects/{id}/issues", 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title": "Test issue"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    private void registerUser(String email) throws Exception {
        String json = """
                {
                    "email": "%s",
                    "displayName": "Test User",
                    "password": "Password123456"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());
    }
}
