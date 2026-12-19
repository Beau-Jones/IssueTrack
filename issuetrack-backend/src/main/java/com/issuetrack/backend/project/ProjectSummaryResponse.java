
package com.issuetrack.backend.project;

public record ProjectSummaryResponse(
        Long id,
        String name,
        String description
) {
}
