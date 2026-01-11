// ⭐ NEW FILE
package com.user.repository;

import com.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for User entity
 * Provides database operations for users
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find user by username
     * Used by Spring Security during login
     */
    @Query("SELECT u FROM User u LEFT JOIN FETCH u.authorities WHERE u.username = :username")
    Optional<User> findByUsername(String username);

    /**
     * Check if username exists
     * Used during registration to prevent duplicates
     */
    Boolean existsByUsername(String username);

    /**
     * Check if email exists
     * Used during registration to prevent duplicates
     */
    Boolean existsByEmail(String email);
}