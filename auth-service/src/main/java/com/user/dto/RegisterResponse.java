// ⭐ NEW FILE
package com.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * DTO for user registration response
 * Sent back to client after registration
 */
@Data
@AllArgsConstructor
public class RegisterResponse {
    private String message;
    private String username;
}