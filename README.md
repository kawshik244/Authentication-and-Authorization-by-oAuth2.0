# OAuth2 Authorization Server + Resource Service + Gateway

This repository contains three Spring Boot services demonstrating an end-to-end OAuth2 / OIDC setup with PKCE and role-based access control:

* **auth-service** — Authorization Server (Spring Authorization Server)
* **book-service** — Resource Server (example REST API)
* **gateway-client** — API Gateway + OAuth2 client (Spring Cloud Gateway)

This README explains everything: prerequisites, how to run locally, how to create users and clients, PKCE details, how to authorize and call APIs (browser & Postman), role management, logout, token lifetime, DB migrations, and production recommendations.

---

## Table of Contents

1. [Prerequisites](#prerequisites)
2. [Quick start - run all services locally](#quick-start)
3. [Database setup & Flyway](#database-setup--flyway)
4. [How to create registered OAuth2 clients (DB / Java)](#create-registered-client)
5. [Create users (registration endpoint or SQL)](#create-users)
6. [PKCE — What it is and how it works in this project](#pkce-explained)
7. [Browser login flow (interactive) — step-by-step](#browser-login-flow)
8. [Programmatic calls (Postman / curl) — client credentials & auth code](#programmatic-calls)
9. [Role management and how roles/authorities are propagated](#role-management)
10. [Token lifetime and how to change it](#token-lifetime)
11. [Logout - local + OIDC logout options](#logout)
12. [Troubleshooting checklist](#troubleshooting)
13. [Security & production recommendations](#production-recommendations)
14. [Useful SQL & curl examples](#examples)

---

## Prerequisites

* Java 17+ (JDK 17 or higher)
* Maven 3.6+ (or use the provided Maven wrapper `mvnw`)
* PostgreSQL (local or container)
* (Optional) Postman for OAuth2 interactive token generation

Ports used (defaults in `application.yml`):

* Auth Service: `127.0.0.1:9000`
* Gateway: `localhost:8090`
* Book (resource) service: `localhost:8091`

> Note: In dev, these run over HTTP. **Do not** use plain HTTP in production — always use TLS.

---

## Quick start

1. Configure PostgreSQL and create databases:

```sql
CREATE DATABASE auth_db;
CREATE DATABASE book_db;
```

2. Update DB credentials in each service `application.yml` if necessary (username/password/host).

3. Run each service (from its module directory) using Maven wrapper or mvn:

```bash
# From auth-service folder
./mvnw spring-boot:run

# From book-service folder
./mvnw spring-boot:run

# From gateway-client folder
./mvnw spring-boot:run
```

4. Check logs for successful startup. Important endpoints:

* Auth server: `http://127.0.0.1:9000/.well-known/openid-configuration` (OIDC metadata)
* JWKS: `http://127.0.0.1:9000/oauth2/jwks`
* Gateway: `http://localhost:8090`
* Book service public endpoint: `http://localhost:8091/public/books`

---

## Database setup & Flyway

Each service uses Flyway migrations located in `classpath:db/migration`. Ensure migrations run successfully on startup. The Authorization Server uses tables such as `oauth2_registered_client`, `oauth2_authorization`, `oauth2_authorization_consent` when JDBC-backed storage is used.

If you prefer manual SQL to register clients, see the examples in [**Examples**](#examples).

---

## Create Registered OAuth2 Client

**Option A — Programmatic / Java (recommended for dev)**

Add a `RegisteredClient` bean or save via `JdbcRegisteredClientRepository` during startup. Example (Java):

```java
RegisteredClient registeredClient = RegisteredClient.withId(UUID.randomUUID().toString())
    .clientId("gateway-client")
    .clientSecret("{bcrypt}$2a$12...") // omit if public
    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
    .redirectUri("http://localhost:8090/login/oauth2/code/gateway-client")
    .scope("openid").scope("profile").scope("email")
    .tokenSettings(TokenSettings.builder()
        .accessTokenTimeToLive(Duration.ofMinutes(60))
        .refreshTokenTimeToLive(Duration.ofDays(7))
        .reuseRefreshTokens(true)
        .build())
    .clientSettings(ClientSettings.builder().requireProofKey(true).build())
    .build();

jdbcRegisteredClientRepository.save(registeredClient);
```

**Option B — SQL insert** (DB-backed repository)

See `Examples` section for a full `INSERT` that places a `gateway-client` row into `oauth2_registered_client`. Key fields:

* `client_settings` JSON must include `settings.client.require-proof-key` = `true` (to enforce PKCE).
* `token_settings` JSON contains TTL durations.

---

## Create Users

### 1) Using Registration API (recommended)

Auth service exposes a public endpoint:

```
POST http://127.0.0.1:9000/api/auth/register
Content-Type: application/json

{
  "username": "admin",
  "email": "admin@example.com",
  "password": "StrongPassword123"
}
```

By default the registration service assigns `ROLE_USER`. For admin you can either:

* register a user and update the DB to add `ROLE_ADMIN`, or
* modify registration service to allow an admin creation step (protected or seeded migration).

### 2) SQL (direct DB insert)

If you prefer SQL, insert into `"user"` and `authority` tables consistent with your schema. If you insert passwords directly, ensure they are BCrypt hashed. Use a Java utility to generate the hash or `bcrypt` command-line tools.

---

## PKCE — What it is & how this project uses it

**PKCE** (Proof Key for Code Exchange) prevents stolen authorization codes from being exchanged by attackers. Flow summary for the Authorization Code grant:

1. Client (Gateway) generates `code_verifier` (secret) and `code_challenge` (SHA-256 of verifier).
2. Client sends user to `/oauth2/authorize` with `code_challenge`.
3. Auth server returns `code` to redirect URI.
4. Client exchanges `code` for tokens at `/oauth2/token` and MUST provide `code_verifier`.
5. Auth server validates `SHA256(code_verifier) == code_challenge` and issues tokens.

In this project:

* Gateway's `ServerOAuth2AuthorizationRequestResolver` adds `code_challenge` when initiating login.
* `RegisteredClient` is set with `requireProofKey(true)` in `client_settings`.
* PKCE is required for browser-based login flows, protecting the authorization code.

**Note**: PKCE does not eliminate `client_id`. For public clients (no secret), set `client_authentication_method` to `none` on the server side. For confidential clients, you can use both `client_secret` + PKCE (defense-in-depth).

---

## Browser login flow (interactive) — step-by-step

1. User opens: `http://localhost:8090/user/books` at Gateway.
2. Gateway detects unauthenticated, starts OAuth2 login: builds authorization URL with `code_challenge` and redirects browser to `http://127.0.0.1:9000/oauth2/authorize?...`.
3. Auth server shows login page. User enters credentials.
4. On success, auth server responds with an authorization `code` and redirects back to Gateway's callback URI.
5. Gateway receives `code` and exchanges it for tokens at `/oauth2/token`, sending `code_verifier`.
6. Auth server validates code + PKCE, issues `access_token` (JWT), `id_token` (OIDC), optionally `refresh_token`.
7. Gateway stores authorized client in session and forwards original request to Book service with `Authorization: Bearer <access_token>`.
8. Book service validates JWT using JWKS at `/oauth2/jwks` and checks roles/authorities.

---

## Programmatic calls (Postman & curl)

### Client Credentials (machine-to-machine)

Register a client with `grant_type=client_credentials` and call token endpoint.

```bash
curl -u "my-client:secret" \
  -d "grant_type=client_credentials&scope=book.read" \
  http://127.0.0.1:9000/oauth2/token
```

Use returned `access_token` to call resource APIs.

### PKCE with Postman (no client secret)

1. On Authorization → OAuth 2.0 → "Get New Access Token" in Postman, set:

   * Auth URL: `http://127.0.0.1:9000/oauth2/authorize`
   * Access Token URL: `http://127.0.0.1:9000/oauth2/token`
   * Client ID: `gateway-client` (if client configured as public)
   * Callback URL: `http://localhost:8090/login/oauth2/code/gateway-client`
   * Check **Use PKCE** and **Leave client secret blank** (server must accept public clients)
2. Click Get New Access Token — follow the login UI flow and Postman will fetch tokens.

---

## Role management (how roles are assigned & used)

* Users have `Authority` entities like `ROLE_USER` and `ROLE_ADMIN`.
* `CustomUserDetailsService` loads user + authorities and Spring Security uses them during authentication.
* `JwtTokenCustomizer` adds `authorities` and `roles` claims to the issued tokens.
* Resource servers and Gateway map `authorities`/`roles` claims from JWT into `GrantedAuthority` objects via `JwtAuthenticationConverter`.

**Common patterns**:

* Give `ROLE_ADMIN` both admin and user rights (ADMIN implies USER) OR keep them exclusive depending on your policy.
* If you want the token to include only a primary role, modify `JwtTokenCustomizer` to filter/choose a primary role prior to adding claims.

---

## Token lifetime (where to change access token / refresh token TTL)

Token TTL is controlled on the Authorization Server **per-registered client** with `TokenSettings`:

```java
TokenSettings.builder()
  .accessTokenTimeToLive(Duration.ofMinutes(60))
  .refreshTokenTimeToLive(Duration.ofDays(7))
  .build()
```

If using JDBC storage, `token_settings` JSON in `oauth2_registered_client` must use `java.time.Duration` values in seconds (e.g. `3600` for 1 hour) inside the JSON structure — see `Examples` below for exact SQL.

**Recommendation**:

* Access token: short (5–15 minutes) for sensitive APIs
* Refresh token: longer (7–30 days) with rotation and revocation support

---

## Logout

The gateway provides a logout endpoint that must:

1. Remove the `OAuth2AuthorizedClient` from the authorized client service
2. Invalidate the Gateway HTTP session
3. Clear the Spring Security context

OIDC Single Logout (RP-initiated) can also be implemented: redirect the user to the auth server's logout endpoint with `id_token_hint` and `post_logout_redirect_uri`.

**Note**: JWTs cannot be revoked (stateless) except via token revocation endpoints or short TTLs.

---

## Troubleshooting

* **Missing ReactiveClientRegistrationRepository**: Ensure Gateway is on the **WebFlux** stack (no `spring-boot-starter-web`) and includes `spring-boot-starter-webflux` + `spring-boot-starter-oauth2-client`.
* **Key rotation / invalid tokens after restart**: Do not use in-memory JWK for production; persist keys or use KMS/keystore.
* **Cannot exchange code without secret**:
