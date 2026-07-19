package com.myboat.signalk.adapter.web.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Verification (signature/issuer/expiry/audience) is delegated entirely to Spring's
 * OAuth2 Resource Server against the Cognito user pool's own JWKS - see issue #11's
 * "Option A" decision; the JwtDecoder that performs it lives in CognitoJwtDecoderConfig,
 * kept separate so tests can swap it for a local-keypair decoder without touching this
 * filter chain. Our code only maps already-verified claims, via
 * JwtToUserPrincipalConverter -> the shared UserPrincipal.fromClaims.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(new JwtToUserPrincipalConverter())));

        return http.build();
    }
}
