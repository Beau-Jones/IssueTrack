
package com.issuetrack.backend.issue;

import java.time.Instant;

public record IssueResponse(
        Long id,
        Long projectId,
        Long assigneeId,
        String assigneeName,
        String title,
        String description,
        IssueStatus status,
        IssuePriority priority,
        String createdBy,
        Instant createdAt
) {
}
