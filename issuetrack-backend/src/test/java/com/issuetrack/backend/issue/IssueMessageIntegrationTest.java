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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueMessageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Test
    void memberCanPostMessageAndRetrieveItLater() throws Exception {
        String email = uniqueEmail("messageauthor");
        registerUser(email, "Discussion Author");

        Project project = projectCreationService.createProject("Website Redesign", null, email);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Fix login redirect", null, email
        );

        mockMvc.perform(post(messagesPath(), project.getId(), issue.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Investigating the redirect issue.")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.issueId").value(issue.getId().intValue()))
                .andExpect(jsonPath("$.authorName").value("Discussion Author"))
                .andExpect(jsonPath("$.content").value("Investigating the redirect issue."))
                .andExpect(jsonPath("$.createdAt").exists());

        // A separate request verifies the message was persisted.
        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].authorName").value("Discussion Author"))
                .andExpect(jsonPath("$[0].content").value("Investigating the redirect issue."));
    }

    @Test
    void messagesAreReturnedOldestFirst() throws Exception {
        String email = uniqueEmail("ordering");
        registerUser(email, "Test User");

        Project project = projectCreationService.createProject("Ordered Messages", null, email);
        Issue issue = issueCreationService.createIssue(project.getId(), "Test Issue", null, email);

        postMessage(project.getId(), issue.getId(), email, "First message");
        postMessage(project.getId(), issue.getId(), email, "Second message");
        postMessage(project.getId(), issue.getId(), email, "Third message");

        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].content").value("First message"))
                .andExpect(jsonPath("$[1].content").value("Second message"))
                .andExpect(jsonPath("$[2].content").value("Third message"));
    }

    @Test
    void issueWithNoMessagesReturnsEmptyList() throws Exception {
        String email = uniqueEmail("emptydiscussion");
        registerUser(email, "Test User");

        Project project = projectCreationService.createProject("Empty Discussion", null, email);
        Issue issue = issueCreationService.createIssue(project.getId(), "New Issue", null, email);

        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonMemberCannotPostOrReadMessages() throws Exception {
        String owner = uniqueEmail("owner");
        String outsider = uniqueEmail("outsider");
        registerUser(owner, "Owner");
        registerUser(outsider, "Outsider");

        Project project = projectCreationService.createProject("Private Project", null, owner);
        Issue issue = issueCreationService.createIssue(
                project.getId(), "Private Issue", null, owner
        );
        postMessage(project.getId(), issue.getId(), owner, "Private discussion");

        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(outsider)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(messagesPath(), project.getId(), issue.getId())
                        .with(user(outsider))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Unauthorized message")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content").value("Private discussion"));
    }

    @Test
    void messagesCannotBeAccessedThroughAnotherProject() throws Exception {
        String email = uniqueEmail("crossproject");
        registerUser(email, "Test User");

        Project projectA = projectCreationService.createProject("Project A", null, email);
        Project projectB = projectCreationService.createProject("Project B", null, email);
        Issue issue = issueCreationService.createIssue(
                projectA.getId(), "Project A Issue", null, email
        );

        mockMvc.perform(get(messagesPath(), projectB.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(messagesPath(), projectB.getId(), issue.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Wrong project")))
                .andExpect(status().isNotFound());

        mockMvc.perform(get(messagesPath(), projectA.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void nonexistentIssueCannotHaveMessagesReadOrPosted() throws Exception {
        String email = uniqueEmail("missingissue");
        registerUser(email, "Test User");
        Project project = projectCreationService.createProject("Test Project", null, email);

        mockMvc.perform(get(messagesPath(), project.getId(), Long.MAX_VALUE)
                        .with(user(email)))
                .andExpect(status().isNotFound());

        mockMvc.perform(post(messagesPath(), project.getId(), Long.MAX_VALUE)
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Missing issue")))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankMessageIsRejected() throws Exception {
        String email = uniqueEmail("blank");
        registerUser(email, "Test User");
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(project.getId(), "Test Issue", null, email);

        mockMvc.perform(post(messagesPath(), project.getId(), issue.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("   ")))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(messagesPath(), project.getId(), issue.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void messageLongerThan2000CharactersIsRejected() throws Exception {
        String email = uniqueEmail("toolong");
        registerUser(email, "Test User");
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(project.getId(), "Test Issue", null, email);

        mockMvc.perform(post(messagesPath(), project.getId(), issue.getId())
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("x".repeat(2001))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String email = uniqueEmail("csrf");
        registerUser(email, "Test User");
        Project project = projectCreationService.createProject("Test Project", null, email);
        Issue issue = issueCreationService.createIssue(project.getId(), "Test Issue", null, email);

        mockMvc.perform(post(messagesPath(), project.getId(), issue.getId())
                        .with(user(email))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Missing CSRF token")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get(messagesPath(), 1L, 1L))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post(messagesPath(), 1L, 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody("Not authenticated")))
                .andExpect(status().isUnauthorized());
    }

    private void postMessage(
            Long projectId,
            Long issueId,
            String email,
            String content) throws Exception {

        mockMvc.perform(post(messagesPath(), projectId, issueId)
                        .with(user(email))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(messageBody(content)))
                .andExpect(status().isCreated());
    }

    private String messagesPath() {
        return "/api/projects/{projectId}/issues/{issueId}/messages";
    }

    private String messageBody(String content) {
        return """
                { "content": "%s" }
                """.formatted(content);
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
