
package com.issuetrack.backend.user;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import java.util.Locale;

@Service
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserRegistrationService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(String email, String displayName, String password) {

        if (email == null || email.isBlank()
                || displayName == null || displayName.isBlank()
                || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Registration fields are required");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidRegistrationException(
                    "password",
                    "Password is too long. Please use a shorter password."
            );
        }

        String passwordHash = passwordEncoder.encode(password);

        User user = new User(
                normalizedEmail,
                displayName.trim(),
                passwordHash
        );

        return userRepository.save(user);
    }
}
