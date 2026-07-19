package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.tenant.Feature;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.SensorDataService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.time.Instant;
import java.util.List;

@Named
public class GetHistoricalDataUseCase {

    private final SensorDataService sensorDataService;
    private final AuthorizationService authorizationService;

    @Inject
    public GetHistoricalDataUseCase(
            SensorDataService sensorDataService,
            AuthorizationService authorizationService) {
        this.sensorDataService = sensorDataService;
        this.authorizationService = authorizationService;
    }

    public List<SensorReading> execute(Input input) {
        UserId userId = UserId.of(input.userId());
        BoatId boatId = BoatId.of(input.boatId());

        authorizationService.requireBoatAccess(userId, boatId);
        authorizationService.requireFeature(userId, Feature.HISTORICAL_CHARTS);

        return sensorDataService.getHistoricalData(boatId, input.path(), input.from(), input.to());
    }

    public record Input(String userId, String boatId, String path, Instant from, Instant to) {}
}
