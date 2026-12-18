
package com.issuetrack.backend.membership;

import com.issuetrack.backend.project.Project;
import com.issuetrack.backend.project.ProjectRepository;
import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class ProjectMembershipRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectMembershipRepository membershipRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldSaveAndRetrieveProjectMembership() {

        // Create and save a user
        User alice = new User(
                "alice-repository-test@example.test",
                "Alice",
                "test-only-password-placeholder"
        );
        alice = userRepository.saveAndFlush(alice);

        // Create and save a project
        Project project = new Project(
                "Website Redesign",
                "Our first test project"
        );
        project = projectRepository.saveAndFlush(project);

        // Associate Alice with the project as its owner
        ProjectMembership membership = new ProjectMembership(
                alice,
                project,
                MembershipRole.OWNER
        );
        membership = membershipRepository.saveAndFlush(membership);

        Long membershipId = membership.getId();

        // Clear cached entities to force a database read
        entityManager.clear();

        // Retrieve the membership from PostgreSQL
        ProjectMembership retrieved = membershipRepository
                .findById(membershipId)
                .orElseThrow();

        // Verify the relationships and role
        assertNotNull(retrieved.getId());
        assertEquals(MembershipRole.OWNER, retrieved.getRole());
        assertEquals("Alice", retrieved.getUser().getDisplayName());
        assertEquals("Website Redesign", retrieved.getProject().getName());
    }
}
