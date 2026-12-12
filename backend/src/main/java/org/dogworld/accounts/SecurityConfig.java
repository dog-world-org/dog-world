package org.dogworld.accounts;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/** No server sessions: every API call carries its own access token. */
@Configuration
class SecurityConfig {

    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; img-src 'self' data:; "
            + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AdminAccess adminAccess) {
        // The first matching rule wins, so the order matters.
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/v1/admin/**").access(adminAccess)
                .requestMatchers("/api/v1/ping", "/actuator/health", "/error").permitAll()
                // These check the password or the refresh cookie themselves.
                .requestMatchers(HttpMethod.POST,
                        "/api/v1/auth/signin", "/api/v1/auth/refresh", "/api/v1/auth/signout").permitAll()
                .requestMatchers("/api/**", "/actuator/**").authenticated()
                // Everything else that only reads is the React app and its files.
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                .anyRequest().authenticated());

        http.sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // CSRF protection is for cookies the browser adds by itself. API calls send a token in a header
        // instead, and the one cookie (refresh) is SameSite=Strict and checked against the Origin header.
        http.csrf(csrf -> csrf.disable());

        http.oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()));

        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));

        return http.build();
    }

    /** Turns the token's role claim into an authority such as ROLE_ADMIN. */
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        // Argon2id
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }
}
