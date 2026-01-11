package com.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcReactiveOAuth2UserService;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.ReactiveOAuth2UserService;
import org.springframework.security.oauth2.client.web.server.DefaultServerOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizationRequestResolver;

import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.endpoint.PkceParameterNames;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.HttpStatusServerEntryPoint;


import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.oauth2.jwt.Jwt;
import reactor.core.publisher.Mono;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.oauth2.server.resource.authentication.JwtReactiveAuthenticationManager;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Gateway Security Configuration with PKCE Support and Custom Authority Mapping
 */
@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(
            ServerHttpSecurity http,
            ServerOAuth2AuthorizationRequestResolver pkceResolver) {


        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)

                .authorizeExchange(exchanges -> exchanges

                        // ✅ Swagger / OpenAPI
                        .pathMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/webjars/**"
                        ).permitAll()

                        .pathMatchers("/public/**").permitAll()
                        .pathMatchers("/login/**", "/oauth2/**", "/logout").permitAll()
                        .pathMatchers("/admin/**").hasAuthority("ROLE_ADMIN")  // Changed from hasRole
                        .pathMatchers("/user/**").hasAuthority("ROLE_USER")// Changed from hasRole
                        .pathMatchers("/api/login", "/api/logout").authenticated()
                        .anyExchange().authenticated()
                )

                .oauth2Login(oauth2 -> oauth2
                        .authorizationRequestResolver(pkceResolver)
                )

                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .jwtDecoder(jwtDecoder())
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())
                        )
                )

                .oauth2Client(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        return NimbusReactiveJwtDecoder.withJwkSetUri("http://127.0.0.1:9000/oauth2/jwks").build();
    }

    @Bean
    public Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();

        // Convert claims -> Collection<GrantedAuthority>
        jwtConverter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Object authoritiesClaim = jwt.getClaim("authorities");
            if (authoritiesClaim instanceof Collection) {
                return ((Collection<?>) authoritiesClaim).stream()
                        .map(Object::toString)
                        .map(SimpleGrantedAuthority::new)
                        .collect(Collectors.toList());
            }
            Object rolesClaim = jwt.getClaim("roles");
            if (rolesClaim instanceof Collection) {
                return ((Collection<?>) rolesClaim).stream()
                        .map(Object::toString)
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .collect(Collectors.toList());
            }
            return Collections.emptyList();
        });

        return new ReactiveJwtAuthenticationConverterAdapter(jwtConverter);
    }

    /**
     * ✅ CRITICAL: Custom OIDC User Service
     * Extracts authorities from JWT's "authorities" claim
     */
    @Bean
    public ReactiveOAuth2UserService<OidcUserRequest, OidcUser> oidcUserService() {
        final OidcReactiveOAuth2UserService delegate = new OidcReactiveOAuth2UserService();

        return (userRequest) -> {
            // Delegate to the default implementation for loading the user
            return delegate.loadUser(userRequest)
                    .map(oidcUser -> {
                        // Extract authorities from the ID token's "authorities" claim
                        Set<GrantedAuthority> mappedAuthorities = new HashSet<>();

                        // Add default OIDC authorities
                        mappedAuthorities.addAll(oidcUser.getAuthorities());

                        // Extract custom "authorities" claim from ID token
                        Object authoritiesClaim = oidcUser.getIdToken().getClaim("authorities");

                        if (authoritiesClaim instanceof Collection) {
                            Collection<?> authorities = (Collection<?>) authoritiesClaim;
                            Set<GrantedAuthority> customAuthorities = authorities.stream()
                                    .map(Object::toString)
                                    .map(SimpleGrantedAuthority::new)
                                    .collect(Collectors.toSet());
                            mappedAuthorities.addAll(customAuthorities);
                        }

                        // Fallback: Extract from "roles" claim if "authorities" not found
                        if (authoritiesClaim == null) {
                            Object rolesClaim = oidcUser.getIdToken().getClaim("roles");
                            if (rolesClaim instanceof Collection) {
                                Collection<?> roles = (Collection<?>) rolesClaim;
                                Set<GrantedAuthority> roleAuthorities = roles.stream()
                                        .map(Object::toString)
                                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                                        .collect(Collectors.toSet());
                                mappedAuthorities.addAll(roleAuthorities);
                            }
                        }

                        // Create new OidcUser with updated authorities
                        return new DefaultOidcUser(
                                mappedAuthorities,
                                oidcUser.getIdToken(),
                                oidcUser.getUserInfo()
                        );
                    });
        };
    }



    /**
     * PKCE Authorization Request Resolver
     */
    @Bean
    public ServerOAuth2AuthorizationRequestResolver pkceResolver(
            ReactiveClientRegistrationRepository clientRegistrationRepository) {

        DefaultServerOAuth2AuthorizationRequestResolver resolver =
                new DefaultServerOAuth2AuthorizationRequestResolver(clientRegistrationRepository);

        resolver.setAuthorizationRequestCustomizer(authorizationRequestCustomizer());

        return resolver;
    }

    /**
     * Customizer that adds PKCE to authorization requests
     */
    private Consumer<OAuth2AuthorizationRequest.Builder> authorizationRequestCustomizer() {
        return builder -> {
            String codeVerifier = generateCodeVerifier();
            String codeChallenge = generateCodeChallenge(codeVerifier);

            builder
                    .additionalParameters(params -> {
                        params.put(PkceParameterNames.CODE_CHALLENGE, codeChallenge);
                        params.put(PkceParameterNames.CODE_CHALLENGE_METHOD, "S256");
                    })
                    .attributes(attrs -> {
                        attrs.put(PkceParameterNames.CODE_VERIFIER, codeVerifier);
                    });
        };
    }

    /**
     * Generate a random code_verifier for PKCE
     */
    private String generateCodeVerifier() {
        SecureRandom secureRandom = new SecureRandom();
        byte[] code = new byte[96];
        secureRandom.nextBytes(code);
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(code);
    }

    /**
     * Generate code_challenge from code_verifier
     */
    private String generateCodeChallenge(String codeVerifier) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}