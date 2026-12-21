
package com.issuetrack.backend.issue;

import com.issuetrack.backend.project.ProjectQueryService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class IssueQueryService {

    private final IssueRepository issueRepository;
    private final ProjectQueryService projectQueryService;

    public IssueQueryService(
            IssueRepository issueRepository,
            ProjectQueryService projectQueryService) {

        this.issueRepository = issueRepository;
        this.projectQueryService = projectQueryService;
    }

    @Transactional(readOnly = true)
    public List<IssueResponse> getIssuesForProject(
            Long projectId,
            String email) {

        projectQueryService.getProjectForUser(projectId, email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        return issueRepository
                .findByProject_IdOrderByIdDesc(projectId)
                .stream()
                .map(issue -> new IssueResponse(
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
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public IssueResponse getIssueForProject(
            Long projectId,
            Long issueId,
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
