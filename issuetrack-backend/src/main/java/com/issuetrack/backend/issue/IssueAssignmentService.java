
package com.issuetrack.backend.issue;

import com.issuetrack.backend.membership.ProjectMembershipRepository;
import com.issuetrack.backend.project.ProjectQueryService;
import com.issuetrack.backend.user.User;
import com.issuetrack.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IssueAssignmentService {

    private final IssueRepository issueRepository;
    private final ProjectQueryService projectQueryService;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public IssueAssignmentService(
            IssueRepository issueRepository,
            ProjectQueryService projectQueryService,
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository) {

        this.issueRepository = issueRepository;
        this.projectQueryService = projectQueryService;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public IssueResponse assignIssue(
            Long projectId,
            Long issueId,
            Long assigneeId,
            String email) {

        projectQueryService.getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        Issue issue = issueRepository
                .findByIdAndProject_Id(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));

        User assignee = null;

        if (assigneeId != null) {
            if (!membershipRepository.existsByProject_IdAndUser_Id(
                    projectId, assigneeId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Assignee must be a project member"
                );
            }

            assignee = userRepository.findById(assigneeId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid assignee"
                    ));
        }

        issue.assignTo(assignee);

        return new IssueResponse(
                issue.getId(),
                issue.getProject().getId(),
                assignee == null ? null : assignee.getId(),
                assignee == null ? null : assignee.getDisplayName(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getStatus(),
                issue.getPriority(),
                issue.getCreatedBy().getEmail(),
                issue.getCreatedAt()
        );
    }
}
