-- Delete existing gateway-client (if exists)
DELETE FROM oauth2_registered_client WHERE client_id = 'gateway-client';

-- Insert corrected gateway-client with proper JSON format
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
             'client_secret_basic',
             'refresh_token,authorization_code',
             'http://localhost:8090/login/oauth2/code/gateway-client',
             'http://localhost:8090/logout',
             'openid,profile,email',
             -- ✅ CORRECTED: Includes @class and proper JSON structure
             '{"@class":"java.util.Collections$UnmodifiableMap","settings.client.require-proof-key":true,"settings.client.require-authorization-consent":false}',
             '{"@class":"java.util.Collections$UnmodifiableMap","settings.token.reuse-refresh-tokens":true,"settings.token.id-token-signature-algorithm":["org.springframework.security.oauth2.jose.jws.SignatureAlgorithm","RS256"],"settings.token.access-token-time-to-live":["java.time.Duration",3600.000000000],"settings.token.access-token-format":{"@class":"org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat","value":"self-contained"},"settings.token.refresh-token-time-to-live":["java.time.Duration",3600.000000000],"settings.token.authorization-code-time-to-live":["java.time.Duration",300.000000000],"settings.token.device-code-time-to-live":["java.time.Duration",300.000000000]}'
         );