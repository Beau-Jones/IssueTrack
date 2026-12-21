package com.issuetrack.backend.membership;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectCreationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProjectMembershipIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Autowired
    private ProjectMembershipRepository membershipRepository;

    @Test
    void ownerCanAddRegisteredUserAsMember() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail);
        registerUser(memberEmail);

        Project project = projectCreationService.createProject("Shared Project", null, ownerEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(ownerEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(memberEmail)))
                .andExpect(status().isCreated());

        ProjectMembership membership = membershipRepository
                .findByProject_IdAndUser_Email(project.getId(), memberEmail)
                .orElseThrow();

        assertEquals(MembershipRole.MEMBER, membership.getRole());
        assertEquals(MembershipRole.OWNER, membershipRepository
                .findByProject_IdAndUser_Email(project.getId(), ownerEmail)
                .orElseThrow()
                .getRole());

        // Confirm the new member can access the project through its existing API.
        mockMvc.perform(get("/api/projects/{projectId}", project.getId())
                        .with(user(memberEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(project.getId().intValue()));
    }

    @Test
    void regularMemberCannotAddAnotherMember() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        String candidateEmail = uniqueEmail("candidate");
        registerUser(ownerEmail);
        registerUser(memberEmail);
        registerUser(candidateEmail);

        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);
        addMember(project.getId(), ownerEmail, memberEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(memberEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(candidateEmail)))
                .andExpect(status().isForbidden());

        assertTrue(membershipRepository
                .findByProject_IdAndUser_Email(project.getId(), candidateEmail)
                .isEmpty());
    }

    @Test
    void nonMemberCannotAddMembers() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String outsiderEmail = uniqueEmail("outsider");
        String candidateEmail = uniqueEmail("candidate");
        registerUser(ownerEmail);
        registerUser(outsiderEmail);
        registerUser(candidateEmail);

        Project project = projectCreationService.createProject("Private Project", null, ownerEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(outsiderEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(candidateEmail)))
                .andExpect(status().isNotFound());

        assertTrue(membershipRepository
                .findByProject_IdAndUser_Email(project.getId(), candidateEmail)
                .isEmpty());
    }

    @Test
    void ownerCannotAddAnUnregisteredUser() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        registerUser(ownerEmail);
        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);

        String missingEmail = uniqueEmail("unregistered");
        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(ownerEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(missingEmail)))
                .andExpect(status().isNotFound());
    }

    @Test
    void addingAnExistingMemberReturnsConflict() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail);
        registerUser(memberEmail);
        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);

        addMember(project.getId(), ownerEmail, memberEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(ownerEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(memberEmail)))
                .andExpect(status().isConflict());
    }

    @Test
    void malformedEmailIsRejected() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        registerUser(ownerEmail);
        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(ownerEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest("not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingCsrfTokenIsRejected() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String candidateEmail = uniqueEmail("candidate");
        registerUser(ownerEmail);
        registerUser(candidateEmail);
        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);

        mockMvc.perform(post(membersPath(), project.getId())
                        .with(user(ownerEmail))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(candidateEmail)))
                .andExpect(status().isForbidden());

        assertTrue(membershipRepository
                .findByProject_IdAndUser_Email(project.getId(), candidateEmail)
                .isEmpty());
    }

    @Test
    void unauthenticatedUserCannotAddMembers() throws Exception {
        mockMvc.perform(post(membersPath(), 1L)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(uniqueEmail("candidate"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownerCanListMembersWithNamesAndRoles() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail);
        registerUser(memberEmail);

        Project project = projectCreationService.createProject("Shared Project", null, ownerEmail);
        addMember(project.getId(), ownerEmail, memberEmail);

        mockMvc.perform(get(membersPath(), project.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value(ownerEmail))
                .andExpect(jsonPath("$[0].displayName").value("Test User"))
                .andExpect(jsonPath("$[0].role").value("OWNER"))
                .andExpect(jsonPath("$[0].userId").isNumber())
                .andExpect(jsonPath("$[0].joinedAt").exists())
                .andExpect(jsonPath("$[1].email").value(memberEmail))
                .andExpect(jsonPath("$[1].role").value("MEMBER"));
    }

    @Test
    void regularMemberCanListProjectMembers() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail);
        registerUser(memberEmail);

        Project project = projectCreationService.createProject("Team Project", null, ownerEmail);
        addMember(project.getId(), ownerEmail, memberEmail);

        mockMvc.perform(get(membersPath(), project.getId())
                        .with(user(memberEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value(ownerEmail))
                .andExpect(jsonPath("$[1].email").value(memberEmail));
    }

    @Test
    void nonMemberCannotListProjectMembers() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String outsiderEmail = uniqueEmail("outsider");
        registerUser(ownerEmail);
        registerUser(outsiderEmail);

        Project project = projectCreationService.createProject("Private Project", null, ownerEmail);

        mockMvc.perform(get(membersPath(), project.getId())
                        .with(user(outsiderEmail)))
                .andExpect(status().isNotFound());
    }

    @Test
    void memberListIsIsolatedToRequestedProject() throws Exception {
        String ownerEmail = uniqueEmail("owner");
        String memberEmail = uniqueEmail("member");
        registerUser(ownerEmail);
        registerUser(memberEmail);

        Project projectA = projectCreationService.createProject("Project A", null, ownerEmail);
        Project projectB = projectCreationService.createProject("Project B", null, ownerEmail);
        addMember(projectA.getId(), ownerEmail, memberEmail);

        mockMvc.perform(get(membersPath(), projectB.getId())
                        .with(user(ownerEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value(ownerEmail))
                .andExpect(jsonPath("$[0].role").value("OWNER"));
    }

    @Test
    void listingMembersOfNonexistentProjectReturnsNotFound() throws Exception {
        String email = uniqueEmail("member");
        registerUser(email);

        mockMvc.perform(get(membersPath(), Long.MAX_VALUE)
                        .with(user(email)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserCannotListMembers() throws Exception {
        mockMvc.perform(get(membersPath(), 1L))
                .andExpect(status().isUnauthorized());
    }

    private void addMember(Long projectId, String ownerEmail, String memberEmail) throws Exception {
        mockMvc.perform(post(membersPath(), projectId)
                        .with(user(ownerEmail))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(memberRequest(memberEmail)))
                .andExpect(status().isCreated());
    }

    private String membersPath() {
        return "/api/projects/{projectId}/members";
    }

    private String memberRequest(String email) {
        return """
                { "email": "%s" }
                """.formatted(email);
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
