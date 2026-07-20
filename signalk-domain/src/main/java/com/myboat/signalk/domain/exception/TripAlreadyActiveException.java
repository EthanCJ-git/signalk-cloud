package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.boat.BoatId;

public class TripAlreadyActiveException extends DomainException {
    public TripAlreadyActiveException(BoatId boatId) {
        super("Trip already active for boat: " + boatId);
    }
}
