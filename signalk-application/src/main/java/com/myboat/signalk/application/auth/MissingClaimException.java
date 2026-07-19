package com.myboat.signalk.application.auth;

/**
 * A verified token was missing a claim UserPrincipal.fromClaims requires. Adapters should
 * treat this as an authentication failure (401), not a server error - see each adapter's
 * Jwt-to-UserPrincipal converter for the translation.
 */
public class MissingClaimException extends RuntimeException {
    public MissingClaimException(String claimName) {
        super("Missing required claim: " + claimName);
    }
}
