package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.model.trip.Trip;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.TripService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class StartTripUseCase {

    private final TripService tripService;
    private final AuthorizationService authorizationService;

    @Inject
    public StartTripUseCase(TripService tripService, AuthorizationService authorizationService) {
        this.tripService = tripService;
        this.authorizationService = authorizationService;
    }

    public Trip execute(String userId, String boatId) {
        BoatId id = BoatId.of(boatId);
        authorizationService.requireBoatAccess(UserId.of(userId), id);
        return tripService.startTrip(id);
    }
}
