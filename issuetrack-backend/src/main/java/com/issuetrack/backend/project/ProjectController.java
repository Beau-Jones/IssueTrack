
package com.issuetrack.backend.project;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectCreationService projectCreationService;

    public ProjectController(
            ProjectCreationService projectCreationService) {

        this.projectCreationService = projectCreationService;
    }

    @PostMapping
    public ResponseEntity<CreateProjectResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        Project project = projectCreationService.createProject(
                request.name(),
                request.description(),
                authentication.getName()
        );

        CreateProjectResponse response = new CreateProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
