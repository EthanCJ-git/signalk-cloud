package com.myboat.signalk.adapter.web.config;

import com.myboat.signalk.application.auth.MissingClaimException;
import com.myboat.signalk.application.auth.UserPrincipal;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Thin Spring-side adapter: extracts verified claims into a plain Map and delegates all
 * mapping logic to the shared, framework-free UserPrincipal.fromClaims (signalk-application),
 * so the Lambda handlers planned in issue #11 can reuse the exact same mapping.
 */
public class JwtToUserPrincipalConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Map<String, String> claims = new HashMap<>();
        jwt.getClaims().forEach((name, value) -> {
            if (value != null) {
                claims.put(name, value.toString());
            }
        });

        UserPrincipal principal;
        try {
            principal = UserPrincipal.fromClaims(claims);
        } catch (MissingClaimException e) {
            throw new InvalidBearerTokenException(e.getMessage(), e);
        }

        return new UsernamePasswordAuthenticationToken(principal, jwt, List.of());
    }
}
