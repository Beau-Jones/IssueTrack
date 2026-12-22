
package com.issuetrack.backend.issue;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/issues")
public class IssueController {

    private final IssueCreationService issueCreationService;
    private final IssueQueryService issueQueryService;
    private final IssueUpdateService issueUpdateService;
    private final IssueAssignmentService issueAssignmentService;
    private final IssueDeletionService issueDeletionService;

    public IssueController(
            IssueCreationService issueCreationService,
            IssueQueryService issueQueryService,
            IssueUpdateService issueUpdateService,
            IssueAssignmentService issueAssignmentService,
            IssueDeletionService issueDeletionService) {

        this.issueCreationService = issueCreationService;
        this.issueQueryService = issueQueryService;
        this.issueUpdateService = issueUpdateService;
        this.issueAssignmentService = issueAssignmentService;
        this.issueDeletionService = issueDeletionService;
    }

    @PostMapping
    public ResponseEntity<IssueResponse> createIssue(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateIssueRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        Issue issue = issueCreationService.createIssue(
                projectId,
                request.title(),
                request.description(),
                authentication.getName()
        );

        IssueResponse response = new IssueResponse(
                issue.getId(),
                projectId,
                null,
                null,
                issue.getTitle(),
                issue.getDescription(),
                issue.getStatus(),
                issue.getPriority(),
                authentication.getName(),
                issue.getCreatedAt()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping
    public List<IssueResponse> listIssues(
            @PathVariable Long projectId,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return issueQueryService.getIssuesForProject(
                projectId,
                authentication.getName()
        );
    }

    @GetMapping("/{issueId}")
    public IssueResponse getIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return issueQueryService.getIssueForProject(
                projectId,
                issueId,
                authentication.getName()
        );
    }

    @PatchMapping("/{issueId}")
    public IssueResponse updateIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @Valid @RequestBody UpdateIssueRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return issueUpdateService.updateIssue(
                projectId,
                issueId,
                request,
                authentication.getName()
        );
    }

    @PatchMapping("/{issueId}/status")
    public IssueResponse updateIssueStatus(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @Valid @RequestBody UpdateIssueStatusRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return issueUpdateService.updateIssueStatus(
                projectId,
                issueId,
                request.status(),
                authentication.getName()
        );
    }

    @PatchMapping("/{issueId}/assignee")
    public IssueResponse assignIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @Valid @RequestBody AssignIssueRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return issueAssignmentService.assignIssue(
                projectId,
                issueId,
                request.assigneeId(),
                authentication.getName()
        );
    }

    @DeleteMapping("/{issueId}")
    public ResponseEntity<Void> deleteIssue(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        issueDeletionService.deleteIssue(
                projectId,
                issueId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}
