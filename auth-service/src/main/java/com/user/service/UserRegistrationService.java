// ⭐ NEW FILE
package com.user.service;

import com.user.dto.RegisterRequest;
import com.user.dto.RegisterResponse;
import com.user.entity.Authority;
import com.user.entity.User;
import com.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * Service for user registration
 * Handles new user creation
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserRegistrationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Transactional
    public RegisterResponse registerUser(RegisterRequest request) {
        log.info("Registering new user: {}", request.getUsername());

        // Validate username not taken
        if (userRepository.existsByUsername(request.getUsername())) {
            log.error("Username already exists: {}", request.getUsername());
            throw new RuntimeException("Username already exists");
        }

        // Validate email not taken
        if (userRepository.existsByEmail(request.getEmail())) {
            log.error("Email already exists: {}", request.getEmail());
            throw new RuntimeException("Email already exists");
        }

        // Create authority (role)
        Authority authority = Authority.builder()
                .username(request.getUsername())
                .authority("ROLE_USER")  // All new users get USER role
                .build();

        // Create user
        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))  // Hash password
                .email(request.getEmail())
                .enabled(true)  // User can log in immediately
                .accountNonExpired(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .authorities(Set.of(authority))
                .build();

        // Save to database
        userRepository.save(user);

        log.info("User registered successfully: {}", user.getUsername());

        return new RegisterResponse("User registered successfully", user.getUsername());
    }
}