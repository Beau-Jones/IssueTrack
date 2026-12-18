
package com.issuetrack.backend.user;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class RegistrationController {

    private final UserRegistrationService registrationService;

    public RegistrationController(
            UserRegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(
            @Valid @RequestBody RegistrationRequest request) {

        User user = registrationService.register(
                request.email(),
                request.displayName(),
                request.password()
        );

        RegistrationResponse response = new RegistrationResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
