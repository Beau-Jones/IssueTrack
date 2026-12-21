
package com.issuetrack.backend.issue;

import java.time.Instant;

public record IssueMessageResponse(
        Long id,
        Long issueId,
        String authorName,
        String content,
        Instant createdAt
) {
}
