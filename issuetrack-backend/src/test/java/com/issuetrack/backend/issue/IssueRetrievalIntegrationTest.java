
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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueRetrievalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Test
    void memberCanRetrieveOnlyIssuesFromRequestedProject() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        Project aliceProject = projectCreationService.createProject(
                "Alice Project", null, alice
        );

        Project bobProject = projectCreationService.createProject(
                "Bob Project", null, bob
        );

        issueCreationService.createIssue(
                aliceProject.getId(), "First issue", "Description", alice
        );

        issueCreationService.createIssue(
                aliceProject.getId(), "Second issue", null, alice
        );

        issueCreationService.createIssue(
                bobProject.getId(), "Bob's issue", null, bob
        );

        mockMvc.perform(get("/api/projects/{id}/issues", aliceProject.getId())
                        .with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("Second issue"))
                .andExpect(jsonPath("$[1].title").value("First issue"))
                .andExpect(jsonPath("$[0].status").value("TODO"))
                .andExpect(jsonPath("$[0].priority").value("MEDIUM"))
                .andExpect(jsonPath("$[0].createdBy").value(alice))
                .andExpect(jsonPath("$[0].projectId")
                        .value(aliceProject.getId().intValue()));
    }

    @Test
    void projectWithNoIssuesReturnsEmptyList() throws Exception {
        String email = "empty-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Empty Project", null, email
        );

        mockMvc.perform(get("/api/projects/{id}/issues", project.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void nonMemberCannotRetrieveIssues() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        Project project = projectCreationService.createProject(
                "Private Project", null, alice
        );

        issueCreationService.createIssue(
                project.getId(), "Private Issue", null, alice
        );

        mockMvc.perform(get("/api/projects/{id}/issues", project.getId())
                        .with(user(bob)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonexistentProjectReturnsNotFound() throws Exception {
        String email = "missing-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        mockMvc.perform(get("/api/projects/{id}/issues", Long.MAX_VALUE)
                        .with(user(email)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserCannotRetrieveIssues() throws Exception {
        mockMvc.perform(get("/api/projects/{id}/issues", 1L))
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

    @Test
    void memberCanRetrieveIndividualIssue() throws Exception {
        String email = "details-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Website Redesign", null, email
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(),
                "Fix login redirect",
                "Login redirects incorrectly",
                email
        );

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(),
                        issue.getId()
                ).with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(issue.getId().intValue()))
                .andExpect(jsonPath("$.projectId")
                        .value(project.getId().intValue()))
                .andExpect(jsonPath("$.title")
                        .value("Fix login redirect"))
                .andExpect(jsonPath("$.description")
                        .value("Login redirects incorrectly"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.createdBy").value(email))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void nonMemberCannotRetrieveIndividualIssue() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        Project project = projectCreationService.createProject(
                "Alice Project", null, alice
        );

        Issue issue = issueCreationService.createIssue(
                project.getId(), "Private Issue", null, alice
        );

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(),
                        issue.getId()
                ).with(user(bob)))
                .andExpect(status().isNotFound());
    }

    @Test
    void issueCannotBeRetrievedThroughAnotherProject() throws Exception {
        String email = "crossproject-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project projectA = projectCreationService.createProject(
                "Project A", null, email
        );

        Project projectB = projectCreationService.createProject(
                "Project B", null, email
        );

        Issue issue = issueCreationService.createIssue(
                projectA.getId(), "Project A Issue", null, email
        );

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        projectB.getId(),
                        issue.getId()
                ).with(user(email)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonexistentIssueReturnsNotFound() throws Exception {
        String email = "missingissue-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Test Project", null, email
        );

        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        project.getId(),
                        Long.MAX_VALUE
                ).with(user(email)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserCannotRetrieveIndividualIssue() throws Exception {
        mockMvc.perform(get(
                        "/api/projects/{projectId}/issues/{issueId}",
                        1L,
                        1L
                ))
                .andExpect(status().isUnauthorized());
    }
}
