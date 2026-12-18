
package com.issuetrack.backend.user;

public record RegistrationResponse(
        Long id,
        String email,
        String displayName
) {
}
