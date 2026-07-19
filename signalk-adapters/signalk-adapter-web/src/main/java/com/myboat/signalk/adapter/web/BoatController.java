package com.myboat.signalk.adapter.web;

import com.myboat.signalk.application.auth.UserPrincipal;
import com.myboat.signalk.application.usecase.*;
import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/boats")
public class BoatController {

    private final ListBoatsUseCase listBoatsUseCase;
    private final GetBoatUseCase getBoatUseCase;
    private final RegisterBoatUseCase registerBoatUseCase;
    private final RemoveBoatUseCase removeBoatUseCase;

    public BoatController(
            ListBoatsUseCase listBoatsUseCase,
            GetBoatUseCase getBoatUseCase,
            RegisterBoatUseCase registerBoatUseCase,
            RemoveBoatUseCase removeBoatUseCase) {
        this.listBoatsUseCase = listBoatsUseCase;
        this.getBoatUseCase = getBoatUseCase;
        this.registerBoatUseCase = registerBoatUseCase;
        this.removeBoatUseCase = removeBoatUseCase;
    }

    @GetMapping
    public ResponseEntity<List<BoatResponse>> listBoats(@AuthenticationPrincipal UserPrincipal principal) {
        List<BoatResponse> boats = listBoatsUseCase.execute(principal.userId())
                .stream()
                .map(BoatResponse::from)
                .toList();

        return ResponseEntity.ok(boats);
    }

    @PostMapping
    public ResponseEntity<BoatRegistrationResponse> registerBoat(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody RegisterBoatRequest request) {

        RegisterBoatUseCase.Output result = registerBoatUseCase.execute(
                new RegisterBoatUseCase.Input(
                        principal.userId(),
                        principal.tenantId(),
                        request.name(),
                        request.serialNumber()
                )
        );

        return ResponseEntity.ok(new BoatRegistrationResponse(
                BoatResponse.from(result.boat()),
                CredentialsResponse.from(result.credentials())
        ));
    }

    @GetMapping("/{boatId}")
    public ResponseEntity<BoatResponse> getBoat(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String boatId) {

        Boat boat = getBoatUseCase.execute(principal.userId(), boatId);
        return ResponseEntity.ok(BoatResponse.from(boat));
    }

    @DeleteMapping("/{boatId}")
    public ResponseEntity<Void> removeBoat(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String boatId) {

        removeBoatUseCase.execute(principal.userId(), boatId);
        return ResponseEntity.noContent().build();
    }

    // DTOs
    public record RegisterBoatRequest(String name, String serialNumber) {}

    public record BoatResponse(
            String id,
            String name,
            String serialNumber,
            String provisioningStatus,
            String lastConnectedAt
    ) {
        public static BoatResponse from(Boat boat) {
            return new BoatResponse(
                    boat.id().value(),
                    boat.name(),
                    boat.serialNumber(),
                    boat.provisioningStatus().name(),
                    boat.lastConnectedAt() != null ? boat.lastConnectedAt().toString() : null
            );
        }
    }

    public record CredentialsResponse(
            String certificatePem,
            String privateKeyPem,
            String rootCaPem,
            String iotEndpoint,
            String thingName
    ) {
        public static CredentialsResponse from(BoatCredentials credentials) {
            return new CredentialsResponse(
                    credentials.certificatePem(),
                    credentials.privateKeyPem(),
                    credentials.rootCaPem(),
                    credentials.iotEndpoint(),
                    credentials.thingName()
            );
        }
    }

    public record BoatRegistrationResponse(BoatResponse boat, CredentialsResponse credentials) {}
}
