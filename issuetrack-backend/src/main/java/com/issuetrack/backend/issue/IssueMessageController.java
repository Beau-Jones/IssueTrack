
package com.issuetrack.backend.issue;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/issues/{issueId}/messages")
public class IssueMessageController {

    private final IssueMessageCreationService creationService;
    private final IssueMessageQueryService queryService;

    public IssueMessageController(
            IssueMessageCreationService creationService,
            IssueMessageQueryService queryService) {

        this.creationService = creationService;
        this.queryService = queryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssueMessageResponse createMessage(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @Valid @RequestBody CreateIssueMessageRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return creationService.createMessage(
                projectId,
                issueId,
                request.content(),
                authentication.getName()
        );
    }

    @GetMapping
    public List<IssueMessageResponse> getMessages(
            @PathVariable Long projectId,
            @PathVariable Long issueId,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return queryService.getMessages(
                projectId,
                issueId,
                authentication.getName()
        );
    }
}
