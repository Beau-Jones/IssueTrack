
package com.issuetrack.backend.project;

import com.issuetrack.backend.issue.IssueMessageRepository;
import com.issuetrack.backend.issue.IssueRepository;
import com.issuetrack.backend.membership.MembershipRole;
import com.issuetrack.backend.membership.ProjectMembership;
import com.issuetrack.backend.membership.ProjectMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectDeletionService {

    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final IssueRepository issueRepository;
    private final IssueMessageRepository messageRepository;

    public ProjectDeletionService(
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            IssueRepository issueRepository,
            IssueMessageRepository messageRepository) {

        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.issueRepository = issueRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional
    public void deleteProject(Long projectId, String email) {

        ProjectMembership membership = membershipRepository
                .findByProject_IdAndUser_Email(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        if (membership.getRole() != MembershipRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only project owners can delete projects"
            );
        }

        Project project = membership.getProject();

        // 1. Remove messages associated with the project's issues.
        messageRepository.deleteForProject(projectId);

        // 2. Remove all issues belonging to the project.
        issueRepository.deleteForProject(projectId);

        // 3. Remove all project memberships.
        membershipRepository.deleteForProject(projectId);

        // 4. Finally, remove the project.
        projectRepository.delete(project);
    }
}
