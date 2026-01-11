-- =====================================================
-- TABLE: oauth2_registered_client
-- PURPOSE: Stores OAuth2 client applications that can request tokens
-- USED BY: Spring Authorization Server
-- OFFICIAL SCHEMA: https://github.com/spring-projects/spring-authorization-server
-- =====================================================

CREATE TABLE oauth2_registered_client (
    -- Primary key (UUID)
                                          id VARCHAR(100) NOT NULL,

    -- Client identification
                                          client_id VARCHAR(100) NOT NULL,                          -- Public client identifier (e.g., "gateway-client")
                                          client_id_issued_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
                                          client_secret VARCHAR(200) DEFAULT NULL,                  -- BCrypt hashed secret (null for public clients)
                                          client_secret_expires_at TIMESTAMP DEFAULT NULL,          -- When secret expires (null = never)
                                          client_name VARCHAR(200) NOT NULL,                        -- Human-readable name

    -- Authentication methods (how client proves identity)
    -- Values: client_secret_basic, client_secret_post, private_key_jwt, client_secret_jwt, none
                                          client_authentication_methods VARCHAR(1000) NOT NULL,

    -- Grant types (OAuth2 flows this client can use)
    -- Values: authorization_code, refresh_token, client_credentials, password
                                          authorization_grant_types VARCHAR(1000) NOT NULL,

    -- Redirect URIs (where to send user after authorization)
                                          redirect_uris VARCHAR(1000) DEFAULT NULL,

    -- Post-logout redirect URIs (where to send user after logout)
                                          post_logout_redirect_uris VARCHAR(1000) DEFAULT NULL,

    -- Scopes (permissions client can request)
    -- Values: openid, profile, email, read, write, etc.
                                          scopes VARCHAR(1000) NOT NULL,

    -- Client settings (JSON configuration)
    -- Example: {"require-proof-key": false, "require-authorization-consent": false}
                                          client_settings VARCHAR(2000) NOT NULL,

    -- Token settings (JSON configuration)
    -- Example: {"access-token-time-to-live": 300, "refresh-token-time-to-live": 3600}
                                          token_settings VARCHAR(2000) NOT NULL,

                                          PRIMARY KEY (id)
);

-- Unique index on client_id (no duplicate client IDs)
CREATE UNIQUE INDEX idx_oauth2_registered_client_client_id ON oauth2_registered_client (client_id);
-- =====================================================
-- INSERT DEFAULT CLIENT: gateway-client
-- =====================================================

-- This is your API Gateway (confidential client)
-- Client ID: gateway-client
-- Client Secret: secret (hashed)
INSERT INTO oauth2_registered_client (
    id,
    client_id,
    client_id_issued_at,
    client_secret,
    client_name,
    client_authentication_methods,
    authorization_grant_types,
    redirect_uris,
    post_logout_redirect_uris,
    scopes,
    client_settings,
    token_settings
) VALUES (
             'gateway-client-id',
             'gateway-client',
             CURRENT_TIMESTAMP,
             '$2a$12$v5fqt1AZPQ4NODe3DIYs8OcsPdbSK3Lw65fEwVGadIC5XENPtt.vu',  -- BCrypt hash of 'secret'
             'Gateway Client',
             'client_secret_basic',  -- Send credentials in Authorization header
             'refresh_token,authorization_code',  -- Can use both grant types
             'http://localhost:8090/login/oauth2/code/gateway-client',  -- Where to redirect after login
             'http://localhost:8090/logout',  -- Where to redirect after logout
             'openid,profile,email',  -- Scopes it can request
             '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":false,"settings.client.require-authorization-consent":false}',
             '{"@class":"java.util.Collections$UnmodifiableMap","settings.token.reuse-refresh-tokens":true,"settings.token.id-token-signature-algorithm":["org.springframework.security.oauth2.jose.jws.SignatureAlgorithm","RS256"],"settings.token.access-token-time-to-live":["java.time.Duration",300.000000000],"settings.token.access-token-format":{"@class":"org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat","value":"self-contained"},"settings.token.refresh-token-time-to-live":["java.time.Duration",3600.000000000],"settings.token.authorization-code-time-to-live":["java.time.Duration",300.000000000],"settings.token.device-code-time-to-live":["java.time.Duration",300.000000000]}'
         );

-- =====================================================
-- HOW TO ADD MORE CLIENTS (e.g., mobile app, another service)
-- =====================================================

-- Example: Mobile App (would use PKCE, no client secret)
-- INSERT INTO oauth2_registered_client (
--     id, client_id, client_name,
--     client_authentication_methods,
--     authorization_grant_types,
--     redirect_uris, scopes,
--     client_settings, token_settings
-- ) VALUES (
--     'mobile-app-id',
--     'mobile-app',
--     'Mobile Application',
--     'none',  -- No secret (public client)
--     'authorization_code,refresh_token',
--     'myapp://callback',
--     'openid,profile,email',
--     '{"require-proof-key": true}',  -- Require PKCE
--     '{"access-token-time-to-live": 300}'
-- );