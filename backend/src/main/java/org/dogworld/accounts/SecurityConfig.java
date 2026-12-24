package org.dogworld.accounts;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

/** No server sessions: every API call carries its own access token. */
@Configuration
@EnableScheduling
class SecurityConfig {

    /** Pages that anyone may read without signing in. Writing to them still needs a token. */
    private static final String[] PUBLIC_READS = {
        "/api/v1/emergency", "/api/v1/legal/**", "/api/v1/faq", "/api/v1/providers/**",
        "/api/v1/settings/public", "/api/v1/first-aid", "/api/v1/first-aid/*", "/api/v1/foods",
        "/api/v1/breeds", "/api/v1/breeds/*", "/api/v1/street-dogs/guide", "/api/v1/directory",
        "/api/v1/directory/*", "/api/v1/feeding-spots", "/api/v1/ngos", "/api/v1/shop-links", "/api/v1/search",
        "/api/v1/media/public/*"
    };

    /**
     * Only our own files, plus pictures from the map tile server named in dogworld.map.tile-url. No inline
     * scripts or style attributes; map markers are styled with a CSS class.
     */
    static String contentSecurityPolicy(String mapTileUrl) {
        return "default-src 'self'; img-src 'self' data: blob: " + tileOrigin(mapTileUrl) + "; "
                + "object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'";
    }

    /** "https://{s}.tile.example.org/{z}/{x}/{y}.png" becomes "https://*.tile.example.org". */
    static String tileOrigin(String mapTileUrl) {
        if (mapTileUrl == null || !mapTileUrl.startsWith("https://")) {
            return "";
        }
        String host = mapTileUrl.substring("https://".length()).split("[/?#]", 2)[0];
        host = host.replace("{s}", "*");
        // Anything that could end the policy or add a new directive is refused.
        return host.matches("[A-Za-z0-9*.:-]+") ? "https://" + host : "";
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
            @Value("${dogworld.map.tile-url:https://tile.openstreetmap.org/{z}/{x}/{y}.png}") String mapTileUrl) {
        // The first matching rule wins, so the order matters.
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/api/v1/admin/**").hasAnyRole("OWNER", "ADMIN")
                .requestMatchers("/api/v1/ping", "/actuator/health", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, PUBLIC_READS).permitAll()
                // These work without an access token.
                .requestMatchers(HttpMethod.POST,
                        "/api/v1/auth/signup", "/api/v1/auth/signin", "/api/v1/auth/refresh",
                        "/api/v1/auth/signout", "/api/v1/auth/verify-email",
                        "/api/v1/auth/reset-request", "/api/v1/auth/reset").permitAll()
                .requestMatchers("/api/**", "/actuator/**").authenticated()
                // Everything else that only reads is the React app and its files.
                .requestMatchers(HttpMethod.GET, "/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/**").permitAll()
                .anyRequest().authenticated());

        http.sessionManagement(sessions -> sessions.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        // CSRF protection is for cookies the browser adds by itself. API calls send a token in a header
        // instead, and the one cookie (refresh) is SameSite=Strict and checked against the Origin header.
        http.csrf(csrf -> csrf.disable());

        AuthenticationEntryPoint notSignedIn = (request, response, error) ->
                ProblemResponses.write(response, HttpStatus.UNAUTHORIZED, "signin.again");
        AccessDeniedHandler notAllowed = (request, response, error) ->
                ProblemResponses.write(response, HttpStatus.FORBIDDEN, "forbidden");

        http.oauth2ResourceServer(server -> server
                .jwt(Customizer.withDefaults())
                .authenticationEntryPoint(notSignedIn)
                .accessDeniedHandler(notAllowed));
        http.exceptionHandling(errors -> errors
                .authenticationEntryPoint(notSignedIn)
                .accessDeniedHandler(notAllowed));

        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(contentSecurityPolicy(mapTileUrl)))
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
