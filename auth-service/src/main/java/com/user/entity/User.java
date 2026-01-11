// ⭐ NEW FILE
package com.user.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * User entity representing a user account
 * Maps to the 'users' table in the database
 *
 * This is used for:
 * 1. Storing user credentials
 * 2. Spring Security authentication
 * 3. User management
 */
@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @NotBlank(message = "Password is required")
    @Column(nullable = false, length = 500)
    private String password;  // Will be BCrypt hashed

    @Email(message = "Email should be valid")
    @Column(unique = true, length = 100)
    private String email;

    // Account status fields (required by Spring Security UserDetails interface)
    @Column(nullable = false)
    @Builder.Default
    private Boolean enabled = true;  // Can user log in?

    @Column(nullable = false)
    @Builder.Default
    private Boolean accountNonExpired = true;  // Has account expired?

    @Column(nullable = false)
    @Builder.Default
    private Boolean accountNonLocked = true;  // Is account locked?

    @Column(nullable = false)
    @Builder.Default
    private Boolean credentialsNonExpired = true;  // Has password expired?

    // One user can have multiple authorities (roles)
    // FetchType.EAGER: Load authorities immediately when loading user
    // CascadeType.ALL: When user is deleted, delete their authorities too
    @OneToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "username", referencedColumnName = "username")
    @Builder.Default
    private Set<Authority> authorities = new HashSet<>();

    // Audit fields
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Automatically set timestamps
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Helper method to add authority
    public void addAuthority(Authority authority) {
        authorities.add(authority);
    }
}