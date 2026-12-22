
package com.issuetrack.backend.project;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectCreationService projectCreationService;
    private final ProjectQueryService projectQueryService;
    private final ProjectDeletionService projectDeletionService;

    public ProjectController(
            ProjectCreationService projectCreationService,
            ProjectQueryService projectQueryService,
            ProjectDeletionService projectDeletionService) {

        this.projectCreationService = projectCreationService;
        this.projectQueryService = projectQueryService;
        this.projectDeletionService = projectDeletionService;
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

    @GetMapping
    public List<ProjectSummaryResponse> listProjects(
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return projectQueryService
                .getProjectsForUser(authentication.getName())
                .stream()
                .map(project -> new ProjectSummaryResponse(
                        project.getId(),
                        project.getName(),
                        project.getDescription()
                ))
                .toList();
    }

    @GetMapping("/{id}")
    public ProjectSummaryResponse getProject(
            @PathVariable Long id,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        Project project = projectQueryService
                .getProjectForUser(id, authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found"
                ));

        return new ProjectSummaryResponse(
                project.getId(),
                project.getName(),
                project.getDescription()
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(
            @PathVariable Long id,
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        projectDeletionService.deleteProject(
                id,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}
