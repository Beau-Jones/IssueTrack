package com.issuetrack.backend.issue;

import com.issuetrack.backend.membership.ProjectMembershipService;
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

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueAssignmentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Autowired
    private ProjectMembershipService membershipService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void ownerCanAssignIssueToMemberAndAssignmentPersists() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("assignee");
        registerUser(ownerEmail, "Project Owner");
        registerUser(memberEmail, "Assigned Member");

        Project project = projectCreationService.createProject("Shared Project", null, ownerEmail);
        membershipService.addMember(project.getId(), memberEmail, ownerEmail);
        Issue issue = createIssue(project, ownerEmail);
        Long memberId = getUserId(memberEmail);

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), memberId, ownerEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(issue.getId().intValue()))
                .andExpect(jsonPath("$.projectId").value(project.getId().intValue()))
                .andExpect(jsonPath("$.assigneeId").value(memberId.intValue()))
                .andExpect(jsonPath("$.assigneeName").value("Assigned Member"))
                .andExpect(jsonPath("$.title").value("Fix login redirect"))
                .andExpect(jsonPath("$.status").value("TODO"));

        // A separate HTTP request confirms the assignment was persisted.
        mockMvc.perform(get(issuePath(), project.getId(), issue.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(memberId.intValue()))
                .andExpect(jsonPath("$.assigneeName").value("Assigned Member"));
    }

    @Test
    void regularMemberCanAssignAnIssue() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail, "Owner");
        registerUser(memberEmail, "Team Member");

        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);
        membershipService.addMember(project.getId(), memberEmail, ownerEmail);
        Issue issue = createIssue(project, ownerEmail);
        Long memberId = getUserId(memberEmail);

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), memberId, memberEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(memberId.intValue()))
                .andExpect(jsonPath("$.assigneeName").value("Team Member"));
    }

    @Test
    void assignmentCanBeClearedAndRemainsUnassigned() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail, "Owner");
        registerUser(memberEmail, "Member");

        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);
        membershipService.addMember(project.getId(), memberEmail, ownerEmail);
        Issue issue = createIssue(project, ownerEmail);

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), getUserId(memberEmail), ownerEmail))
                .andExpect(status().isOk());

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), null, ownerEmail))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(nullValue()))
                .andExpect(jsonPath("$.assigneeName").value(nullValue()));

        mockMvc.perform(get(issuePath(), project.getId(), issue.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(nullValue()))
                .andExpect(jsonPath("$.assigneeName").value(nullValue()));
    }

    @Test
    void cannotAssignSomeoneWhoIsNotAProjectMember() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String outsiderEmail = uniqueEmail("outsider");
        registerUser(ownerEmail, "Owner");
        registerUser(outsiderEmail, "Outsider");

        Project project = projectCreationService.createProject("Private Project", null, ownerEmail);
        Issue issue = createIssue(project, ownerEmail);

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), getUserId(outsiderEmail), ownerEmail))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(issuePath(), project.getId(), issue.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(nullValue()));
    }

    @Test
    void membershipInAnotherProjectDoesNotAllowAssignment() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail, "Owner");
        registerUser(memberEmail, "Member");

        Project projectA = projectCreationService.createProject("Project A", null, ownerEmail);
        Project projectB = projectCreationService.createProject("Project B", null, ownerEmail);
        membershipService.addMember(projectA.getId(), memberEmail, ownerEmail);
        Issue issueB = createIssue(projectB, ownerEmail);

        mockMvc.perform(patchAssignment(projectB.getId(), issueB.getId(), getUserId(memberEmail), ownerEmail))
                .andExpect(status().isBadRequest());
    }

    @Test
    void nonMemberCannotAssignIssue() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String outsiderEmail = uniqueEmail("outsider");
        registerUser(ownerEmail, "Owner");
        registerUser(outsiderEmail, "Outsider");

        Project project = projectCreationService.createProject("Private Project", null, ownerEmail);
        Issue issue = createIssue(project, ownerEmail);

        mockMvc.perform(patchAssignment(project.getId(), issue.getId(), getUserId(ownerEmail), outsiderEmail))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(issuePath(), project.getId(), issue.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assigneeId").value(nullValue()));
    }

    @Test
    void issueCannotBeAssignedThroughAnotherProject() throws Exception {
        String email = uniqueEmail("owner");
        registerUser(email, "Owner");
        Project projectA = projectCreationService.createProject("Project A", null, email);
        Project projectB = projectCreationService.createProject("Project B", null, email);
        Issue issueA = createIssue(projectA, email);

        mockMvc.perform(patchAssignment(projectB.getId(), issueA.getId(), getUserId(email), email))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonexistentIssueCannotBeAssigned() throws Exception {
        String email = uniqueEmail("owner");
        registerUser(email, "Owner");
        Project project = projectCreationService.createProject("Test Project", null, email);

        mockMvc.perform(patchAssignment(project.getId(), Long.MAX_VALUE, getUserId(email), email))
                .andExpect(status().isNotFound());
    }

    @Test
    void assignmentRequiresCsrfToken() throws Exception {
        String email = uniqueEmail("owner");
        registerUser(email, "Owner");
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = createIssue(project, email);

        mockMvc.perform(patch(assignmentPath(), project.getId(), issue.getId())
                        .with(user(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentBody(getUserId(email))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotAssignIssue() throws Exception {
        mockMvc.perform(patch(assignmentPath(), 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignmentBody(null)))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder patchAssignment(
            Long projectId, Long issueId, Long assigneeId, String email) {
        return patch(assignmentPath(), projectId, issueId)
                .with(user(email))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentBody(assigneeId));
    }

    private String assignmentPath() {
        return "/api/projects/{projectId}/issues/{issueId}/assignee";
    }

    private String issuePath() {
        return "/api/projects/{projectId}/issues/{issueId}";
    }

    private Issue createIssue(Project project, String creatorEmail) {
        return issueCreationService.createIssue(
                project.getId(), "Fix login redirect", "Original description", creatorEmail
        );
    }

    private Long getUserId(String email) {
        return userRepository.findByEmail(email).orElseThrow().getId();
    }

    private String assignmentBody(Long assigneeId) {
        return "{\"assigneeId\": " + (assigneeId == null ? "null" : assigneeId) + "}";
    }

    private String uniqueEmail(String prefix) {
        return prefix + "-" + UUID.randomUUID() + "@example.com";
    }

    private void registerUser(String email, String displayName) throws Exception {
        String requestBody = """
                {
                  "email": "%s",
                  "displayName": "%s",
                  "password": "SecureTestPassword123!"
                }
                """.formatted(email, displayName);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().is2xxSuccessful());
    }
}
