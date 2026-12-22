
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.ProjectQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class IssueUpdateService {

    private final IssueRepository issueRepository;
    private final ProjectQueryService projectQueryService;

    public IssueUpdateService(
            IssueRepository issueRepository,
            ProjectQueryService projectQueryService) {

        this.issueRepository = issueRepository;
        this.projectQueryService = projectQueryService;
    }

    @Transactional
    public IssueResponse updateIssue(
            Long projectId,
            Long issueId,
            UpdateIssueRequest request,
            String email) {

        Issue issue = getAuthorizedIssue(projectId, issueId, email);

        String title = request.title().trim();

        if (title.isBlank() || title.length() > 200) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Issue title must be between 1 and 200 characters"
            );
        }

        issue.updateDetails(
                title,
                request.description(),
                request.status(),
                request.priority()
        );

        return toResponse(issue);
    }

    @Transactional
    public IssueResponse updateIssueStatus(
            Long projectId,
            Long issueId,
            IssueStatus status,
            String email) {

        Issue issue = getAuthorizedIssue(projectId, issueId, email);

        if (status == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Issue status is required"
            );
        }

        issue.updateDetails(
                issue.getTitle(),
                issue.getDescription(),
                status,
                issue.getPriority()
        );

        return toResponse(issue);
    }

    private Issue getAuthorizedIssue(
            Long projectId,
            Long issueId,
            String email) {

        projectQueryService.getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        return issueRepository
                .findByIdAndProject_Id(issueId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Issue not found"
                ));
    }

    private IssueResponse toResponse(Issue issue) {
        return new IssueResponse(
                issue.getId(),
                issue.getProject().getId(),
                issue.getAssignee() == null
                        ? null
                        : issue.getAssignee().getId(),
                issue.getAssignee() == null
                        ? null
                        : issue.getAssignee().getDisplayName(),
                issue.getTitle(),
                issue.getDescription(),
                issue.getStatus(),
                issue.getPriority(),
                issue.getCreatedBy().getEmail(),
                issue.getCreatedAt()
        );
    }
}
