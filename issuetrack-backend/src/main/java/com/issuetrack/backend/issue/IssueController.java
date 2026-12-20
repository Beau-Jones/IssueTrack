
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

    public IssueController(
            IssueCreationService issueCreationService,
            IssueQueryService issueQueryService) {

        this.issueCreationService = issueCreationService;
        this.issueQueryService = issueQueryService;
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
}
