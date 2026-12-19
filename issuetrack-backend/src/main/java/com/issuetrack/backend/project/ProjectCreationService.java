
package com.issuetrack.backend.project;

import com.issuetrack.backend.membership.MembershipRole;
import com.issuetrack.backend.membership.ProjectMembership;
import com.issuetrack.backend.membership.ProjectMembershipRepository;
import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectCreationService {

    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public ProjectCreationService(
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository) {

        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Project createProject(
            String name,
            String description,
            String creatorEmail) {

        User creator = userRepository.findByEmail(creatorEmail)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user not found"
                        )
                );

        Project project = projectRepository.save(
                new Project(name, description)
        );

        ProjectMembership membership = new ProjectMembership(
                creator,
                project,
                MembershipRole.OWNER
        );

        membershipRepository.save(membership);

        return project;
    }
}
