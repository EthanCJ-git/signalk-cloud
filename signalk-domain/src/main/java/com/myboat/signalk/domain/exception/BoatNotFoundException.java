package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.boat.BoatId;

public class BoatNotFoundException extends DomainException {
    public BoatNotFoundException(BoatId boatId) {
        super("Boat not found: " + boatId);
    }
}
