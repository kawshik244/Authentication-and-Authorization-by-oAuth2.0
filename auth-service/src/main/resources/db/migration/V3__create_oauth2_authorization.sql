-- =====================================================
-- TABLE: oauth2_authorization
-- PURPOSE: Stores all issued OAuth2 tokens and authorization codes
-- USED BY: Spring Authorization Server to track active tokens
-- OFFICIAL SCHEMA: https://github.com/spring-projects/spring-authorization-server
-- =====================================================

-- This table is the "token database" - every time someone logs in,
-- an entry is created here with their tokens

CREATE TABLE oauth2_authorization (
    -- Primary key
                                      id VARCHAR(100) NOT NULL,

    -- Which client requested this authorization?
                                      registered_client_id VARCHAR(100) NOT NULL,

    -- Which user is this authorization for?
                                      principal_name VARCHAR(200) NOT NULL,

    -- What OAuth2 flow was used?
                                      authorization_grant_type VARCHAR(100) NOT NULL,

    -- What scopes were authorized?
                                      authorized_scopes VARCHAR(1000) DEFAULT NULL,

    -- Additional attributes (JSON)
                                      attributes TEXT DEFAULT NULL,

    -- State parameter (for CSRF protection)
                                      state VARCHAR(500) DEFAULT NULL,

    -- =====================================================
    -- AUTHORIZATION CODE (short-lived, 5 minutes)
    -- =====================================================
                                      authorization_code_value TEXT DEFAULT NULL,           -- The actual code
                                      authorization_code_issued_at TIMESTAMP DEFAULT NULL,  -- When issued
                                      authorization_code_expires_at TIMESTAMP DEFAULT NULL, -- When expires
                                      authorization_code_metadata TEXT DEFAULT NULL,        -- Additional info

    -- =====================================================
    -- ACCESS TOKEN (JWT, typically 5-30 minutes)
    -- =====================================================
                                      access_token_value TEXT DEFAULT NULL,                 -- The actual JWT
                                      access_token_issued_at TIMESTAMP DEFAULT NULL,        -- When issued
                                      access_token_expires_at TIMESTAMP DEFAULT NULL,       -- When expires
                                      access_token_metadata TEXT DEFAULT NULL,              -- Token metadata
                                      access_token_type VARCHAR(100) DEFAULT NULL,          -- Usually "Bearer"
                                      access_token_scopes VARCHAR(1000) DEFAULT NULL,       -- Scopes in this token

    -- =====================================================
    -- OIDC ID TOKEN (JWT with user identity info)
    -- =====================================================
                                      oidc_id_token_value TEXT DEFAULT NULL,                -- The ID token
                                      oidc_id_token_issued_at TIMESTAMP DEFAULT NULL,
                                      oidc_id_token_expires_at TIMESTAMP DEFAULT NULL,
                                      oidc_id_token_metadata TEXT DEFAULT NULL,

    -- =====================================================
    -- REFRESH TOKEN (long-lived, typically 30 days)
    -- =====================================================
                                      refresh_token_value TEXT DEFAULT NULL,                -- Opaque token
                                      refresh_token_issued_at TIMESTAMP DEFAULT NULL,
                                      refresh_token_expires_at TIMESTAMP DEFAULT NULL,
                                      refresh_token_metadata TEXT DEFAULT NULL,

    -- =====================================================
    -- USER CODE (for device flow, not used in your setup)
    -- =====================================================
                                      user_code_value TEXT DEFAULT NULL,
                                      user_code_issued_at TIMESTAMP DEFAULT NULL,
                                      user_code_expires_at TIMESTAMP DEFAULT NULL,
                                      user_code_metadata TEXT DEFAULT NULL,

    -- =====================================================
    -- DEVICE CODE (for device flow, not used in your setup)
    -- =====================================================
                                      device_code_value TEXT DEFAULT NULL,
                                      device_code_issued_at TIMESTAMP DEFAULT NULL,
                                      device_code_expires_at TIMESTAMP DEFAULT NULL,
                                      device_code_metadata TEXT DEFAULT NULL,

                                      PRIMARY KEY (id)
);

-- Index for faster lookups by client
CREATE INDEX idx_oauth2_authorization_registered_client_id
    ON oauth2_authorization (registered_client_id);

-- Index for faster lookups by user
CREATE INDEX idx_oauth2_authorization_principal_name
    ON oauth2_authorization (principal_name);


-- =====================================================
-- EXAMPLE DATA (what an entry looks like after login)
-- =====================================================

-- After user "prime" logs in via "gateway-client", a row like this is created:
-- id: "550e8400-e29b-41d4-a716-446655440000"
-- registered_client_id: "gateway-client-id"
-- principal_name: "prime"
-- authorization_grant_type: "authorization_code"
-- authorized_scopes: "openid,profile,email"
-- access_token_value: "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
-- access_token_issued_at: "2024-12-17 10:00:00"
-- access_token_expires_at: "2024-12-17 10:05:00"
-- refresh_token_value: "xyz789..."
-- refresh_token_issued_at: "2024-12-17 10:00:00"
-- refresh_token_expires_at: "2024-12-18 10:00:00"
