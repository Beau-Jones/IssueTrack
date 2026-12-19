
package com.issuetrack.backend.project;

public record CreateProjectResponse(
        Long id,
        String name,
        String description
) {
}
