-- =====================================================
-- TABLE: users
-- PURPOSE: Stores user account information for authentication
-- USED BY: Spring Security's UserDetailsService
-- =====================================================

CREATE TABLE users (
    -- Primary key
                       id BIGSERIAL PRIMARY KEY,

    -- Authentication credentials
                       username VARCHAR(50) NOT NULL UNIQUE,
                       password VARCHAR(500) NOT NULL,  -- BCrypt hashed password

    -- Contact information
                       email VARCHAR(100) UNIQUE,

    -- Account status flags (required by Spring Security UserDetails)
                       enabled BOOLEAN NOT NULL DEFAULT TRUE,                    -- Can user log in?
                       account_non_expired BOOLEAN NOT NULL DEFAULT TRUE,        -- Has account expired?
                       account_non_locked BOOLEAN NOT NULL DEFAULT TRUE,         -- Is account locked?
                       credentials_non_expired BOOLEAN NOT NULL DEFAULT TRUE,    -- Has password expired?

    -- Audit fields
                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for faster username lookups (used on every login)
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email ON users(email);

-- =====================================================
-- TABLE: authorities
-- PURPOSE: Stores user roles/permissions (Many-to-Many with users)
-- USED BY: Spring Security for authorization decisions
-- =====================================================

CREATE TABLE authorities (
                             id BIGSERIAL PRIMARY KEY,
                             username VARCHAR(50) NOT NULL,
                             authority VARCHAR(50) NOT NULL,  -- Format: ROLE_USER, ROLE_ADMIN, etc.

    -- Foreign key to users table
                             CONSTRAINT fk_authorities_users
                                 FOREIGN KEY (username)
                                     REFERENCES users(username)
                                     ON DELETE CASCADE  -- If user deleted, delete their authorities too
);

-- Composite unique index: One user can't have same role twice
CREATE UNIQUE INDEX ix_auth_username ON authorities (username, authority);

-- Index for faster authority lookups
CREATE INDEX idx_authorities_username ON authorities(username);


-- =====================================================
-- INSERT DEFAULT DATA
-- =====================================================

-- Insert admin user (username: admin, password: admin123)
-- Password hash generated with: BCryptPasswordEncoder().encode("admin123")
INSERT INTO users (username, password, email, enabled, account_non_expired, account_non_locked, credentials_non_expired)
VALUES ('admin', '$2a$12$VmbJymcZeor34/vo1J97zOm7HOgHI0PTsISoLD.T5RhGnwcorW4RS', 'admin@example.com', true, true, true, true);

INSERT INTO authorities (username, authority) VALUES ('admin', 'ROLE_ADMIN');
INSERT INTO authorities (username, authority) VALUES ('admin', 'ROLE_USER');

-- Insert test user prime (username: prime, password: agen)
-- Password hash generated with: BCryptPasswordEncoder().encode("agen")
INSERT INTO users (username, password, email, enabled, account_non_expired, account_non_locked, credentials_non_expired)
VALUES ('prime', '$2a$12$3sQogJ.zJgGkkb1Y5zKxmOA6ujxLfQOrojqWoL45iZYcPdFNho/uu', 'prime@example.com', true, true, true, true);

INSERT INTO authorities (username, authority) VALUES ('prime', 'ROLE_USER');