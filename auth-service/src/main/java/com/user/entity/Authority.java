// ⭐ NEW FILE
package com.user.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Authority entity representing user roles/permissions
 * Maps to the 'authorities' table in the database
 *
 * This is used for:
 * 1. Storing user roles (ROLE_USER, ROLE_ADMIN, etc.)
 * 2. Spring Security authorization
 * 3. Access control decisions
 */
@Entity
@Table(name = "authorities")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Authority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;  // Which user this authority belongs to

    @Column(nullable = false, length = 50)
    private String authority;  // Role name, e.g., "ROLE_USER", "ROLE_ADMIN"
}