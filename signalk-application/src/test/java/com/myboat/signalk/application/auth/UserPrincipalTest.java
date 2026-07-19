package com.myboat.signalk.application.auth;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserPrincipalTest {

    @Test
    void mapsVerifiedClaimsToPrincipal() {
        UserPrincipal principal = UserPrincipal.fromClaims(Map.of(
                "sub", "user-123",
                "custom:tenant_id", "tenant-456",
                "email", "skipper@example.com"
        ));

        assertThat(principal.userId()).isEqualTo("user-123");
        assertThat(principal.tenantId()).isEqualTo("tenant-456");
        assertThat(principal.email()).isEqualTo("skipper@example.com");
    }

    @Test
    void toleratesMissingEmailClaim() {
        UserPrincipal principal = UserPrincipal.fromClaims(Map.of(
                "sub", "user-123",
                "custom:tenant_id", "tenant-456"
        ));

        assertThat(principal.email()).isNull();
    }

    @Test
    void rejectsMissingUserIdClaim() {
        assertThatThrownBy(() -> UserPrincipal.fromClaims(Map.of("custom:tenant_id", "tenant-456")))
                .isInstanceOf(MissingClaimException.class)
                .hasMessageContaining("sub");
    }

    @Test
    void rejectsMissingTenantIdClaim() {
        assertThatThrownBy(() -> UserPrincipal.fromClaims(Map.of("sub", "user-123")))
                .isInstanceOf(MissingClaimException.class)
                .hasMessageContaining("custom:tenant_id");
    }

    @Test
    void rejectsBlankRequiredClaim() {
        assertThatThrownBy(() -> UserPrincipal.fromClaims(Map.of("sub", " ", "custom:tenant_id", "tenant-456")))
                .isInstanceOf(MissingClaimException.class);
    }
}
