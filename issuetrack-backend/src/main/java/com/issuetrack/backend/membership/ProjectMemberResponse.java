
package com.issuetrack.backend.membership;

import java.time.OffsetDateTime;

public record ProjectMemberResponse(
        Long userId,
        String displayName,
        String email,
        MembershipRole role,
        OffsetDateTime joinedAt
) {
}
