UPDATE oauth2_registered_client
SET client_settings = '{"settings.client.require-proof-key":true,"settings.client.require-authorization-consent":false}'
WHERE client_id = 'gateway-client';
