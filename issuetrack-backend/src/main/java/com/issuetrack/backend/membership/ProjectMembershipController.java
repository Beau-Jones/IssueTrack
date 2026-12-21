package com.issuetrack.backend.membership;

import java.util.List;

import com.issuetrack.backend.project.AddProjectMemberRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
public class ProjectMembershipController {

    private final ProjectMembershipService membershipService;
    private final ProjectMembershipQueryService queryService;

    public ProjectMembershipController(
            ProjectMembershipService membershipService,
            ProjectMembershipQueryService queryService) {

        this.membershipService = membershipService;
        this.queryService = queryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addMember(
            @PathVariable Long projectId,
            @Valid @RequestBody AddProjectMemberRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        membershipService.addMember(
                projectId,
                request.email(),
                authentication.getName()
        );
    }

    @GetMapping
    public List<ProjectMemberResponse> getMembers(
            @PathVariable Long projectId,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return queryService.getMembers(
                projectId,
                authentication.getName()
        );
    }
}
