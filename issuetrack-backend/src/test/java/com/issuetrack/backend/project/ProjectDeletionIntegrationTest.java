
package com.issuetrack.backend.project;

import com.issuetrack.backend.issue.Issue;
import com.issuetrack.backend.issue.IssueCreationService;
import com.issuetrack.backend.issue.IssueMessageRepository;
import com.issuetrack.backend.issue.IssueRepository;
import com.issuetrack.backend.membership.ProjectMembershipRepository;
import com.issuetrack.backend.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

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
class ProjectDeletionIntegrationTest {

    private static final String PROJECT_URL =
            "/api/projects/{projectId}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private IssueCreationService issueCreationService;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMembershipRepository membershipRepository;

    @Autowired
    private IssueRepository issueRepository;

    @Autowired
    private IssueMessageRepository messageRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void ownerCanDeleteProjectAndAllRelatedRecords()
            throws Exception {

        String owner = uniqueEmail("owner");
        String member = uniqueEmail("member");

        registerUser(owner);
        registerUser(member);

        Project deletedProject = createProject(owner);
        Project retainedProject = createProject(owner);

        addMember(deletedProject.getId(), owner, member);

        Issue firstIssue = createIssue(deletedProject.getId(), owner);
        Issue secondIssue = createIssue(deletedProject.getId(), owner);
        Issue retainedIssue = createIssue(retainedProject.getId(), owner);

        postMessage(
                deletedProject.getId(),
                firstIssue.getId(),
                member,
                "First project discussion"
        );

        postMessage(
                deletedProject.getId(),
                secondIssue.getId(),
                owner,
                "Second project discussion"
        );

        postMessage(
                retainedProject.getId(),
                retainedIssue.getId(),
                owner,
                "Unrelated project discussion"
        );

        mockMvc.perform(delete(
                        PROJECT_URL,
                        deletedProject.getId()
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // The project and both issues are deleted.
        assertFalse(projectRepository.existsById(deletedProject.getId()));
        assertFalse(issueRepository.existsById(firstIssue.getId()));
        assertFalse(issueRepository.existsById(secondIssue.getId()));

        // Their discussion messages are deleted.
        assertTrue(
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                firstIssue.getId()
                        )
                        .isEmpty()
        );

        assertTrue(
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                secondIssue.getId()
                        )
                        .isEmpty()
        );

        // No membership records remain for the deleted project.
        assertTrue(
                membershipRepository
                        .findByProject_IdOrderByIdAsc(
                                deletedProject.getId()
                        )
                        .isEmpty()
        );

        // Unrelated project data remains intact.
        assertTrue(projectRepository.existsById(retainedProject.getId()));
        assertTrue(issueRepository.existsById(retainedIssue.getId()));

        assertTrue(
                !messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(
                                retainedIssue.getId()
                        )
                        .isEmpty()
        );

        assertFalse(
                membershipRepository
                        .findByProject_IdOrderByIdAsc(
                                retainedProject.getId()
                        )
                        .isEmpty()
        );

        // Deleting a project never deletes its users.
        assertTrue(userRepository.findByEmail(owner).isPresent());
        assertTrue(userRepository.findByEmail(member).isPresent());

        mockMvc.perform(get(
                        PROJECT_URL,
                        deletedProject.getId()
                ).with(user(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void ownerCanDeleteEmptyProject() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        Project project = createProject(owner);

        mockMvc.perform(delete(
                        PROJECT_URL,
                        project.getId()
                )
                        .with(user(owner))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        assertFalse(projectRepository.existsById(project.getId()));

        assertTrue(
                membershipRepository
                        .findByProject_IdOrderByIdAsc(project.getId())
                        .isEmpty()
        );

        assertTrue(userRepository.findByEmail(owner).isPresent());
    }

    @Test
    void memberCannotDeleteProject() throws Exception {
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
                "Protected message"
        );

        mockMvc.perform(delete(
                        PROJECT_URL,
                        project.getId()
                )
                        .with(user(member))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertProjectDataRemains(project.getId(), issue.getId());
    }

    @Test
    void nonMemberCannotDeleteProject() throws Exception {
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
                "Private message"
        );

        mockMvc.perform(delete(
                        PROJECT_URL,
                        project.getId()
                )
                        .with(user(outsider))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        assertProjectDataRemains(project.getId(), issue.getId());
    }

    @Test
    void ownerOfAnotherProjectCannotDeleteThisProject()
            throws Exception {

        String firstOwner = uniqueEmail("first");
        String secondOwner = uniqueEmail("second");

        registerUser(firstOwner);
        registerUser(secondOwner);

        createProject(firstOwner);

        Project protectedProject = createProject(secondOwner);
        Issue issue = createIssue(protectedProject.getId(), secondOwner);

        postMessage(
                protectedProject.getId(),
                issue.getId(),
                secondOwner,
                "Protected message"
        );

        mockMvc.perform(delete(
                        PROJECT_URL,
                        protectedProject.getId()
                )
                        .with(user(firstOwner))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        assertProjectDataRemains(
                protectedProject.getId(),
                issue.getId()
        );
    }

    @Test
    void missingProjectReturnsNotFound() throws Exception {
        String owner = uniqueEmail("owner");
        registerUser(owner);

        mockMvc.perform(delete(
                        PROJECT_URL,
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
                        PROJECT_URL,
                        project.getId()
                )
                        .with(user(owner)))
                .andExpect(status().isForbidden());

        assertProjectDataRemains(project.getId(), issue.getId());
    }

    @Test
    void unauthenticatedUserCannotDeleteProject() throws Exception {
        mockMvc.perform(delete(
                        PROJECT_URL,
                        1L
                )
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    private void assertProjectDataRemains(
            Long projectId,
            Long issueId) {

        assertTrue(projectRepository.existsById(projectId));
        assertTrue(issueRepository.existsById(issueId));

        assertFalse(
                membershipRepository
                        .findByProject_IdOrderByIdAsc(projectId)
                        .isEmpty()
        );

        assertFalse(
                messageRepository
                        .findByIssue_IdOrderByCreatedAtAscIdAsc(issueId)
                        .isEmpty()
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
                        "/api/projects/{projectId}/issues/{issueId}/messages",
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
