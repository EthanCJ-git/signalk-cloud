package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.trip.Trip;
import com.myboat.signalk.domain.model.trip.TripId;

import java.util.Optional;

public interface TripRepository {
    void save(Trip trip);
    Optional<Trip> findById(TripId id);
    Optional<Trip> findActiveByBoat(BoatId boatId);
}
