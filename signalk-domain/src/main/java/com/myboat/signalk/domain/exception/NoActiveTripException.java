package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.boat.BoatId;

public class NoActiveTripException extends DomainException {
    public NoActiveTripException(BoatId boatId) {
        super("No active trip for boat: " + boatId);
    }
}
