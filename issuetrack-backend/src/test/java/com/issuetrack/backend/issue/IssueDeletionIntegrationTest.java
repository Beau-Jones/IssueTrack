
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IssueDeletionIntegrationTest {

    private static final String ISSUE_URL =
            "/api/projects/{projectId}/issues/{issueId}";

    private static final String MESSAGE_URL =
            "/api/projects/{projectId}/issues/{issueId}/messages";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Autowired
    private IssueRepository issueRepository;

    @Autowired
    private IssueMessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void ownerCanDeleteIssueAndMessagesWithoutAffectingOtherRecords()
            throws Exception {

        String owner = uniqueEmail("owner");
        String member = uniqueEmail("member");

        registerUser(owner);
        registerUser(member);

        Project project = createProject(owner);
        Project otherProject = createProject(owner);

        addMember(project.getId(), owner, member);

        Issue deletedIssue = createIssue(project.getId(), owner);
        Issue retainedIssue = createIssue(project.getId(), owner);
        Issue unrelatedIssue = createIssue(otherProject.getId(), owner);

        // A project member authors the message being deleted.
        postMessage(
                project.getId(),
                deletedIssue.getId(),
                member,
                "Message to delete"
        );

        postMessage(
                project.getId(),
                retainedIssue.getId(),
                owner,
                "Message to keep"
        );

        postMessage(
                otherProject.getId(),
                unrelatedIssue.getId(),
                owner,
                "Unrelated project message"
        );

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        deletedIssue.getId()
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // The issue and its messages are permanently removed.
        assertFalse(issueRepository.existsById(deletedIssue.getId()));
        assertEquals(
                0,
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                deletedIssue.getId()
                        ).size()
        );

        mockMvc.perform(get(
                        ISSUE_URL,
                        project.getId(),
                        deletedIssue.getId()
                ).with(user(owner)))
                .andExpect(status().isNotFound());

        // Other issues and discussions remain intact.
        assertTrue(issueRepository.existsById(retainedIssue.getId()));
        assertTrue(issueRepository.existsById(unrelatedIssue.getId()));

        assertEquals(
                1,
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                retainedIssue.getId()
                        ).size()
        );

        assertEquals(
                1,
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                unrelatedIssue.getId()
                        ).size()
        );

        // Deleting a message never deletes its author.
        assertTrue(userRepository.findByEmail(member).isPresent());
        assertTrue(userRepository.findByEmail(owner).isPresent());
    }

    @Test
    void ownerCanDeleteIssueWithNoMessages() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project project = createProject(owner);
        Issue issue = createIssue(project.getId(), owner);

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        issue.getId()
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertFalse(issueRepository.existsById(issue.getId()));
    }

    @Test
    void projectMemberCannotDeleteIssue() throws Exception {
        String owner = uniqueEmail("owner");
        String member = uniqueEmail("member");

        registerUser(owner);
        registerUser(member);

        Project project = createProject(owner);
        Issue issue = createIssue(project.getId(), owner);

        addMember(project.getId(), owner, member);
        postMessage(
                project.getId(),
                issue.getId(),
                owner,
                "Protected discussion"
        );

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        issue.getId()
                )
                        .with(user(member))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertIssueAndMessageRemain(issue.getId());
    }

    @Test
    void nonMemberCannotDeleteIssue() throws Exception {
        String owner = uniqueEmail("owner");
        String outsider = uniqueEmail("outsider");

        registerUser(owner);
        registerUser(outsider);

        Project project = createProject(owner);
        Issue issue = createIssue(project.getId(), owner);

        postMessage(
                project.getId(),
                issue.getId(),
                owner,
                "Private discussion"
        );

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        issue.getId()
                )
                        .with(user(outsider))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        assertIssueAndMessageRemain(issue.getId());
    }

    @Test
    void issueCannotBeDeletedThroughAnotherProject() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project projectA = createProject(owner);
        Project projectB = createProject(owner);

        Issue issue = createIssue(projectA.getId(), owner);

        postMessage(
                projectA.getId(),
                issue.getId(),
                owner,
                "Original discussion"
        );

        mockMvc.perform(delete(
                        ISSUE_URL,
                        projectB.getId(),
                        issue.getId()
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        assertIssueAndMessageRemain(issue.getId());
    }

    @Test
    void missingIssueReturnsNotFound() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project project = createProject(owner);

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        Long.MAX_VALUE
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project project = createProject(owner);
        Issue issue = createIssue(project.getId(), owner);

        postMessage(
                project.getId(),
                issue.getId(),
                owner,
                "Must not be deleted"
        );

        mockMvc.perform(delete(
                        ISSUE_URL,
                        project.getId(),
                        issue.getId()
                )
                        .with(user(owner)))
                .andExpect(status().isForbidden());

        assertIssueAndMessageRemain(issue.getId());
    }

    @Test
    void unauthenticatedUserCannotDeleteIssue() throws Exception {
        mockMvc.perform(delete(
                        ISSUE_URL,
                        1L,
                        1L
                )
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    private void assertIssueAndMessageRemain(Long issueId) {
        assertTrue(issueRepository.existsById(issueId));

        assertEquals(
                1,
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(issueId)
                        .size()
        );
    }

    private Project createProject(String owner) {
        return projectCreationService.createProject(
                "Deletion Test Project",
                null,
                owner
        );
    }

    private Issue createIssue(Long projectId, String creator) {
        return issueCreationService.createIssue(
                projectId,
                "Deletion Test Issue",
                "Test description",
                creator
        );
    }

    private void postMessage(
            Long projectId,
            Long issueId,
            String author,
            String content) throws Exception {

        mockMvc.perform(post(
                        MESSAGE_URL,
                        projectId,
                        issueId
                )
                        .with(user(author))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"content": "%s"}
                                """.formatted(content)))
                .andExpect(status().isCreated());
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
