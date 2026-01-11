CREATE TABLE oauth2_authorization_consent (
    -- Composite primary key
                                              registered_client_id VARCHAR(100) NOT NULL,   -- Which client?
                                              principal_name VARCHAR(200) NOT NULL,          -- Which user?

    -- What permissions were granted?
    -- Format: "SCOPE_openid,SCOPE_profile,SCOPE_email"
                                              authorities VARCHAR(1000) NOT NULL,

                                              PRIMARY KEY (registered_client_id, principal_name)
);

CREATE INDEX idx_oauth2_authorization_consent_principal_name
    ON oauth2_authorization_consent (principal_name);