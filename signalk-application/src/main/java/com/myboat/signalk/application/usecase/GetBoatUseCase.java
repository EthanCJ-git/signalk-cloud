package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.BoatService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class GetBoatUseCase {

    private final BoatService boatService;
    private final AuthorizationService authorizationService;

    @Inject
    public GetBoatUseCase(BoatService boatService, AuthorizationService authorizationService) {
        this.boatService = boatService;
        this.authorizationService = authorizationService;
    }

    public Boat execute(String userId, String boatId) {
        BoatId id = BoatId.of(boatId);
        authorizationService.requireBoatAccess(UserId.of(userId), id);
        return boatService.getBoat(id);
    }
}
