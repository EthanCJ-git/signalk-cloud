package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.BoatService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class RegisterBoatUseCase {

    private final BoatService boatService;
    private final AuthorizationService authorizationService;

    @Inject
    public RegisterBoatUseCase(BoatService boatService, AuthorizationService authorizationService) {
        this.boatService = boatService;
        this.authorizationService = authorizationService;
    }

    public Output execute(Input input) {
        TenantId tenantId = TenantId.of(input.tenantId());
        authorizationService.requireCanManageBoats(UserId.of(input.userId()), tenantId);

        BoatService.BoatRegistrationResult result = boatService.registerBoat(
                tenantId,
                input.name(),
                input.serialNumber()
        );

        return new Output(result.boat(), result.credentials());
    }

    public record Input(String userId, String tenantId, String name, String serialNumber) {}

    public record Output(Boat boat, BoatCredentials credentials) {}
}
