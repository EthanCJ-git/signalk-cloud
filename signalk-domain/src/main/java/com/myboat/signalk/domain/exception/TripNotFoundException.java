package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.trip.TripId;

public class TripNotFoundException extends DomainException {
    public TripNotFoundException(TripId tripId) {
        super("Trip not found: " + tripId);
    }
}
