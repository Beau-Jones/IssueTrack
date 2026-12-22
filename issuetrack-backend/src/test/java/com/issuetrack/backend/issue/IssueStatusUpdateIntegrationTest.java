
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectCreationService;
import com.issuetrack.backend.user.UserRepository;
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
class IssueStatusUpdateIntegrationTest {

    private static final String STATUS_URL =
            "/api/projects/{projectId}/issues/{issueId}/status";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void ownerCanUpdateStatusWithoutChangingOtherFields() throws Exception {
        String owner = uniqueEmail("owner");
        String member = uniqueEmail("member");

        registerUser(owner);
        registerUser(member);

        Project project = projectCreationService.createProject(
                "Test Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(),
                "Original Issue",
                "Original description",
                owner
        );

        addMember(project.getId(), owner, member);

        Long memberId = userRepository.findByEmail(member)
                .orElseThrow()
                .getId();

        // Assign the issue before changing its status.
        mockMvc.perform(patch(
                        "/api/projects/{projectId}/issues/{issueId}/assignee",
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"assigneeId": %d}
                                """.formatted(memberId)))
                .andExpect(status().isOk());

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("IN_PROGRESS")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.title").value("Original Issue"))
                .andExpect(jsonPath("$.description").value("Original description"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.assigneeId").value(memberId.intValue()))
                .andExpect(jsonPath("$.assigneeName").value("Test User"))
                .andExpect(jsonPath("$.createdBy").value(owner));

        // A separate GET confirms the database persisted the change.
        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                ).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.title").value("Original Issue"))
                .andExpect(jsonPath("$.description").value("Original description"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.assigneeId").value(memberId.intValue()));
    }

    @Test
    void projectMemberCanUpdateStatus() throws Exception {
        String owner = uniqueEmail("owner");
        String member = uniqueEmail("member");

        registerUser(owner);
        registerUser(member);

        Project project = projectCreationService.createProject(
                "Shared Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Shared Issue", null, owner
        );

        addMember(project.getId(), owner, member);

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(member))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DONE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(), issue.getId()
                ).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void nonMemberCannotUpdateStatus() throws Exception {
        String owner = uniqueEmail("owner");
        String outsider = uniqueEmail("outsider");

        registerUser(owner);
        registerUser(outsider);

        Project project = projectCreationService.createProject(
                "Private Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Private Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(outsider))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DONE")))
                .andExpect(status().isNotFound());

        assertStatus(project.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void issueCannotBeUpdatedThroughAnotherProject() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project projectA = projectCreationService.createProject(
                "Project A", null, owner
        );

        Project projectB = projectCreationService.createProject(
                "Project B", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                projectA.getId(), "Original Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        projectB.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DONE")))
                .andExpect(status().isNotFound());

        assertStatus(projectA.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void missingStatusIsRejected() throws Exception {
        String owner = uniqueEmail("missing");
        registerUser(owner);

        Project project = projectCreationService.createProject(
                "Test Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Test Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        assertStatus(project.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void nullStatusIsRejected() throws Exception {
        String owner = uniqueEmail("nullstatus");
        registerUser(owner);

        Project project = projectCreationService.createProject(
                "Test Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Test Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": null}
                                """))
                .andExpect(status().isBadRequest());

        assertStatus(project.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void invalidStatusIsRejected() throws Exception {
        String owner = uniqueEmail("invalid");
        registerUser(owner);

        Project project = projectCreationService.createProject(
                "Test Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Test Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("PENDING_REVIEW")))
                .andExpect(status().isBadRequest());

        assertStatus(project.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String owner = uniqueEmail("csrf");
        registerUser(owner);

        Project project = projectCreationService.createProject(
                "Test Project", null, owner
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Test Issue", null, owner
        );

        mockMvc.perform(patch(
                        STATUS_URL,
                        project.getId(), issue.getId()
                )
                        .with(user(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DONE")))
                .andExpect(status().isForbidden());

        assertStatus(project.getId(), issue.getId(), owner, "TODO");
    }

    @Test
    void unauthenticatedUserCannotUpdateStatus() throws Exception {
        mockMvc.perform(patch(
                        STATUS_URL,
                        1L, 1L
                )
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(statusBody("DONE")))
                .andExpect(status().isUnauthorized());
    }

    private void assertStatus(
            Long projectId,
            Long issueId,
            String email,
            String expectedStatus) throws Exception {

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        projectId, issueId
                ).with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus));
    }

    private void addMember(
            Long projectId,
            String owner,
            String member) throws Exception {

        mockMvc.perform(post(
                        "/api/projects/{projectId}/members",
                        projectId
                )
                        .with(user(owner))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s"}
                                """.formatted(member)))
                .andExpect(status().isCreated());
    }

    private String statusBody(String status) {
        return """
                {"status": "%s"}
                """.formatted(status);
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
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
