package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatCredentials;

import java.util.concurrent.CompletableFuture;

public interface FleetProvisioner {
    CompletableFuture<ProvisioningResult> provisionBoat(Boat boat);
    CompletableFuture<Void> deprovisionBoat(Boat boat);

    record ProvisioningResult(
            String thingName,
            String certificateArn,
            BoatCredentials credentials
    ) {}
}
