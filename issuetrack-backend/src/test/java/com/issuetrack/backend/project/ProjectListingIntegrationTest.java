
package com.issuetrack.backend.project;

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
class ProjectListingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProjectCreationService projectCreationService;

    @Test
    void userOnlySeesTheirOwnProjects() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        projectCreationService.createProject(
                "Alice Project", "Alice's work", alice);

        projectCreationService.createProject(
                "Bob Project", "Bob's work", bob);

        mockMvc.perform(get("/api/projects").with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Alice Project"));
    }

    @Test
    void userWithNoProjectsGetsEmptyList() throws Exception {
        String email = "empty-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        mockMvc.perform(get("/api/projects").with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unauthenticatedUserCannotListProjects() throws Exception {
        mockMvc.perform(get("/api/projects"))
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
    void memberCanRetrieveProjectDetails() throws Exception {
        String email = "details-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        Project project = projectCreationService.createProject(
                "Website Redesign",
                "Track tasks and bugs",
                email
        );

        mockMvc.perform(get("/api/projects/{id}", project.getId())
                        .with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(project.getId().intValue()))
                .andExpect(jsonPath("$.name")
                        .value("Website Redesign"))
                .andExpect(jsonPath("$.description")
                        .value("Track tasks and bugs"));
    }

    @Test
    void nonMemberCannotRetrieveProject() throws Exception {
        String alice = "alice-" + UUID.randomUUID() + "@example.com";
        String bob = "bob-" + UUID.randomUUID() + "@example.com";

        registerUser(alice);
        registerUser(bob);

        Project project = projectCreationService.createProject(
                "Alice Private Project",
                "Private work",
                alice
        );

        mockMvc.perform(get("/api/projects/{id}", project.getId())
                        .with(user(bob)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonexistentProjectReturnsNotFound() throws Exception {
        String email = "missing-" + UUID.randomUUID() + "@example.com";
        registerUser(email);

        mockMvc.perform(get("/api/projects/{id}", Long.MAX_VALUE)
                        .with(user(email)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unauthenticatedUserCannotRetrieveProject() throws Exception {
        mockMvc.perform(get("/api/projects/{id}", 1L))
                .andExpect(status().isUnauthorized());
    }
}
