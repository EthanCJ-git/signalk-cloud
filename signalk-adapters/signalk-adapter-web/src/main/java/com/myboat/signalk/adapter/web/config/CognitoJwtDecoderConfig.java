package com.myboat.signalk.adapter.web.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
@EnableConfigurationProperties(WebSecurityProperties.class)
public class CognitoJwtDecoderConfig {

    @Bean
    public JwtDecoder jwtDecoder(WebSecurityProperties properties) {
        String issuerUri = "https://cognito-idp.%s.amazonaws.com/%s"
                .formatted(properties.getRegion(), properties.getCognito().getUserPoolId());

        NimbusJwtDecoder decoder = (NimbusJwtDecoder) JwtDecoders.fromIssuerLocation(issuerUri);

        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
        // Cognito access tokens (what API clients send) carry client_id + token_use rather
        // than the OIDC "aud" claim - both must be checked to bind the token to this pool's
        // app client and reject id tokens presented as bearer tokens.
        OAuth2TokenValidator<Jwt> withClientId =
                new JwtClaimValidator<>("client_id", properties.getCognito().getClientId()::equals);
        OAuth2TokenValidator<Jwt> withTokenUse = new JwtClaimValidator<>("token_use", "access"::equals);

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, withClientId, withTokenUse));

        return decoder;
    }
}
