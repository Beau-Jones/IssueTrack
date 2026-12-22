
package com.issuetrack.backend.issue;

import com.issuetrack.backend.membership.MembershipRole;
import com.issuetrack.backend.membership.ProjectMembership;
import com.issuetrack.backend.membership.ProjectMembershipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IssueDeletionService {

    private final IssueRepository issueRepository;
    private final IssueMessageRepository messageRepository;
    private final ProjectMembershipRepository membershipRepository;

    public IssueDeletionService(
            IssueRepository issueRepository,
            IssueMessageRepository messageRepository,
            ProjectMembershipRepository membershipRepository) {

        this.issueRepository = issueRepository;
        this.messageRepository = messageRepository;
        this.membershipRepository = membershipRepository;
    }

    @Transactional
    public void deleteIssue(
            Long projectId,
            Long issueId,
            String email) {

        ProjectMembership membership = membershipRepository
                .findByProject_IdAndUser_Email(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        if (membership.getRole() != MembershipRole.OWNER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only project owners can delete issues"
            );
        }

        Issue issue = issueRepository
                .findByIdAndProject_Id(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));

        // Remove dependent discussion messages first.
        messageRepository.deleteForIssue(issueId);

        // Remove the issue itself.
        issueRepository.delete(issue);
    }
}
