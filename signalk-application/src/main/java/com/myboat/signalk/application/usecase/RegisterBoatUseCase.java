package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.service.BoatService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class RegisterBoatUseCase {

    private final BoatService boatService;

    @Inject
    public RegisterBoatUseCase(BoatService boatService) {
        this.boatService = boatService;
    }

    public Output execute(Input input) {
        BoatService.BoatRegistrationResult result = boatService.registerBoat(
                TenantId.of(input.tenantId()),
                input.name(),
                input.serialNumber()
        );

        return new Output(result.boat(), result.credentials());
    }

    public record Input(String tenantId, String name, String serialNumber) {}

    public record Output(Boat boat, BoatCredentials credentials) {}
}
