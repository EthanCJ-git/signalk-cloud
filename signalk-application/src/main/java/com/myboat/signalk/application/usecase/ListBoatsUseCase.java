package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.BoatService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import java.util.List;

@Named
public class ListBoatsUseCase {

    private final BoatService boatService;
    private final AuthorizationService authorizationService;

    @Inject
    public ListBoatsUseCase(BoatService boatService, AuthorizationService authorizationService) {
        this.boatService = boatService;
        this.authorizationService = authorizationService;
    }

    public List<Boat> execute(String userId) {
        return authorizationService.getAccessibleBoats(UserId.of(userId))
                .stream()
                .map(boatService::getBoat)
                .toList();
    }
}
