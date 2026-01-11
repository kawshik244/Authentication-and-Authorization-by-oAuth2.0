package com.gateway.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2RefreshToken;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Test API", description = "Test endpoints")
public class AuthController {

    @GetMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RegisteredOAuth2AuthorizedClient("gateway-client") OAuth2AuthorizedClient authorizedClient,
            Authentication authentication) {

        log.info("Login request from user: {}", authentication.getName());

        try {
            // Extract OAuth2 tokens
            OAuth2AccessToken accessToken = authorizedClient.getAccessToken();
            OAuth2RefreshToken refreshToken = authorizedClient.getRefreshToken();


            // Extract authorities
            Set<String> authorities = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toSet());

            // Extract roles from authorities
            Set<String> roles = authorities.stream()
                    .filter(auth -> auth.startsWith("ROLE_"))
                    .map(auth -> auth.substring(5))
                    .collect(Collectors.toSet());

            // Build response
            Map<String, Object> response = new HashMap<>();

            // Token details (same as Postman gives you)
            response.put("access_token", accessToken.getTokenValue());
            response.put("token_type", "Bearer");
            response.put("expires_in", calculateExpiresIn(accessToken.getExpiresAt()));

            if (refreshToken != null) {
                response.put("refresh_token", refreshToken.getTokenValue());
            }


            // User details
            response.put("username", authentication.getName());
            response.put("roles", roles);

            // Timestamps
            response.put("expires_at", accessToken.getExpiresAt());

            log.info("Login successful for user: {}", authentication.getName());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.error("Login failed: {}", e.getMessage(), e);

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "authentication_failed");
            errorResponse.put("error_description", e.getMessage());

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }
    }

    @GetMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Logged out successfully");
        response.put("redirect_url", "http://localhost:8090/api/login");

        return ResponseEntity.ok(response);
    }

    private long calculateExpiresIn(Instant expiresAt) {
        if (expiresAt == null) {
            return 0;
        }
        long seconds = expiresAt.getEpochSecond() - Instant.now().getEpochSecond();
        return Math.max(0, seconds);
    }
}
