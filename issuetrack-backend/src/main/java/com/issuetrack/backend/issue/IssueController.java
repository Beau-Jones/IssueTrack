
package com.issuetrack.backend.issue;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.PatchMapping;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/issues")
public class IssueController {

    private final IssueCreationService issueCreationService;
    private final IssueQueryService issueQueryService;
    private final IssueUpdateService issueUpdateService;

    public IssueController(
            IssueCreationService issueCreationService,
            IssueQueryService issueQueryService,
            IssueUpdateService issueUpdateService) {

        this.issueCreationService = issueCreationService;
        this.issueQueryService = issueQueryService;
        this.issueUpdateService = issueUpdateService;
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
}
