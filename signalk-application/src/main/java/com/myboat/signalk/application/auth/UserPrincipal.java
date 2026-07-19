package com.myboat.signalk.application.auth;

import java.util.Map;

/**
 * Authenticated request identity, shared by every inbound adapter (Spring web,
 * and eventually Lambda) that terminates a verified JWT. Framework-free: verification
 * itself stays on the platform (Spring OAuth2 Resource Server / API Gateway Cognito
 * authorizer); this type only maps already-verified claims into our own shape.
 */
public record UserPrincipal(String userId, String tenantId, String email) {

    public static final String CLAIM_USER_ID = "sub";
    public static final String CLAIM_TENANT_ID = "custom:tenant_id";
    public static final String CLAIM_EMAIL = "email";

    public static UserPrincipal fromClaims(Map<String, String> claims) {
        return new UserPrincipal(
                requireClaim(claims, CLAIM_USER_ID),
                requireClaim(claims, CLAIM_TENANT_ID),
                claims.get(CLAIM_EMAIL)
        );
    }

    private static String requireClaim(Map<String, String> claims, String name) {
        String value = claims.get(name);
        if (value == null || value.isBlank()) {
            throw new MissingClaimException(name);
        }
        return value;
    }
}
