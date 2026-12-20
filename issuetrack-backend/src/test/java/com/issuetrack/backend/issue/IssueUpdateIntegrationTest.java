package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectCreationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueUpdateIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Test
    void memberCanUpdateIssueAndChangesPersist() throws Exception {
        String email = uniqueEmail("update");
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Website Redesign", null, email
        );
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Fix login redirect", "Original description", email
        );

        String requestBody = """
                {
                  "title": "  Fix authentication redirect  ",
                  "description": "Investigating session handling",
                  "status": "IN_PROGRESS",
                  "priority": "HIGH"
                }
                """;

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                )
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(issue.getId().intValue()))
                .andExpect(jsonPath("$.projectId").value(project.getId().intValue()))
                .andExpect(jsonPath("$.title").value("Fix authentication redirect"))
                .andExpect(jsonPath("$.description").value("Investigating session handling"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.createdBy").value(email));

        // A separate request confirms the update was committed to the database.
        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                ).with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fix authentication redirect"))
                .andExpect(jsonPath("$.description").value("Investigating session handling"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.priority").value("HIGH"));
    }

    @Test
    void nonMemberCannotUpdateIssue() throws Exception {
        String alice = uniqueEmail("owner");
        String bob = uniqueEmail("outsider");
        registerUser(alice);
        registerUser(bob);

        Project project = projectCreationService.createProject("Alice Project", null, alice);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Private Issue", null, alice
        );

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                )
                        .with(user(bob))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                ).with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Private Issue"))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void issueCannotBeUpdatedThroughAnotherProject() throws Exception {
        String email = uniqueEmail("crossproject");
        registerUser(email);

        Project projectA = projectCreationService.createProject("Project A", null, email);
        Project projectB = projectCreationService.createProject("Project B", null, email);
        Issue issue = issueCreationService.createIssue(
                projectA.getId(), "Original Issue", null, email
        );

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        projectB.getId(), issue.getId()
                )
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        projectA.getId(), issue.getId()
                ).with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Original Issue"))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void invalidStatusIsRejected() throws Exception {
        String email = uniqueEmail("invalidstatus");
        registerUser(email);
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Original Issue", null, email
        );

        String requestBody = """
                {
                  "title": "Updated Issue",
                  "description": "Description",
                  "status": "PENDING_REVIEW",
                  "priority": "HIGH"
                }
                """;

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                )
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void blankTitleIsRejected() throws Exception {
        String email = uniqueEmail("blanktitle");
        registerUser(email);
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Original Issue", null, email
        );

        String requestBody = """
                {
                  "title": "   ",
                  "description": "Description",
                  "status": "DONE",
                  "priority": "LOW"
                }
                """;

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                )
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String email = uniqueEmail("csrf");
        registerUser(email);
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Original Issue", null, email
        );

        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                )
                        .with(user(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotUpdateIssue() throws Exception {
        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}",
                        1L, 1L
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdateBody()))
                .andExpect(status().isUnauthorized());
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }

    private String validUpdateBody() {
        return """
                {
                  "title": "Updated Issue",
                  "description": "Updated description",
                  "status": "DONE",
                  "priority": "HIGH"
                }
                """;
    }

    private void registerUser(String email) throws Exception {
        String requestBody = """
                {
                  "email": "%s",
                  "displayName": "Test User",
                  "password": "SecureTestPassword123!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().is2xxSuccessful());
    }
}
