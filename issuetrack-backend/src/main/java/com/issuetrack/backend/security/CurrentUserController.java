
package com.issuetrack.backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CurrentUserController {

    @GetMapping("/api/auth/me")
    public CurrentUserResponse currentUser(
            @CurrentSecurityContext(expression = "authentication")
            Authentication authentication) {

        return new CurrentUserResponse(authentication.getName());
    }

    public record CurrentUserResponse(String email) {
    }
}
