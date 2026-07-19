package com.myboat.signalk.adapter.web;

import com.myboat.signalk.adapter.web.config.SecurityConfig;
import com.myboat.signalk.application.usecase.GetBoatUseCase;
import com.myboat.signalk.application.usecase.ListBoatsUseCase;
import com.myboat.signalk.application.usecase.RegisterBoatUseCase;
import com.myboat.signalk.application.usecase.RemoveBoatUseCase;
import com.myboat.signalk.domain.exception.UnauthorizedAccessException;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies the SecurityConfig filter chain + JwtToUserPrincipalConverter wiring end to end,
 * using a locally-signed JWT (a test-only JwtDecoder built from a local RSA key pair replaces
 * CognitoJwtDecoderConfig's issuer-backed one, so no network call to Cognito happens here).
 */
@WebMvcTest(controllers = BoatController.class)
@Import({SecurityConfig.class, BoatControllerSecurityTest.TestSecurityBeans.class})
class BoatControllerSecurityTest {

    private static KeyPair keyPair;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ListBoatsUseCase listBoatsUseCase;
    @MockBean
    private GetBoatUseCase getBoatUseCase;
    @MockBean
    private RegisterBoatUseCase registerBoatUseCase;
    @MockBean
    private RemoveBoatUseCase removeBoatUseCase;

    @BeforeAll
    static void generateKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
    }

    @TestConfiguration
    static class TestSecurityBeans {
        @Bean
        JwtDecoder jwtDecoder() {
            return NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic()).build();
        }
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/boats"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void authenticatedRequestIsMappedToPrincipalAndSucceeds() throws Exception {
        when(listBoatsUseCase.execute("user-1")).thenReturn(List.of());

        mockMvc.perform(get("/api/boats").header("Authorization", "Bearer " + signedJwt(validClaims())))
                .andExpect(status().isOk());
    }

    @Test
    void tokenMissingTenantClaimIsRejectedAsUnauthorized() throws Exception {
        Map<String, Object> claims = validClaims();
        claims.remove("custom:tenant_id");

        mockMvc.perform(get("/api/boats").header("Authorization", "Bearer " + signedJwt(claims)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthorizedAccessExceptionFromUseCaseMapsTo403() throws Exception {
        when(listBoatsUseCase.execute(any())).thenThrow(new UnauthorizedAccessException("not a member"));

        mockMvc.perform(get("/api/boats").header("Authorization", "Bearer " + signedJwt(validClaims())))
                .andExpect(status().isForbidden());
    }

    private static Map<String, Object> validClaims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", "user-1");
        claims.put("custom:tenant_id", "tenant-1");
        claims.put("email", "skipper@example.com");
        claims.put("client_id", "test-client");
        claims.put("token_use", "access");
        return claims;
    }

    private static String signedJwt(Map<String, Object> claims) throws JOSEException {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(3600)));
        claims.forEach(builder::claim);

        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), builder.build());
        jwt.sign(new RSASSASigner((RSAPrivateKey) keyPair.getPrivate()));
        return jwt.serialize();
    }
}
