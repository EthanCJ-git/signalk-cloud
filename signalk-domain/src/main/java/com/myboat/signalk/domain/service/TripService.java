package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.BoatNotFoundException;
import com.myboat.signalk.domain.exception.NoActiveTripException;
import com.myboat.signalk.domain.exception.TripAlreadyActiveException;
import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.trip.Trip;
import com.myboat.signalk.domain.model.trip.TripId;
import com.myboat.signalk.domain.port.outbound.BoatRepository;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.StateStore;
import com.myboat.signalk.domain.port.outbound.TripRepository;

import java.time.Instant;
import java.util.Optional;

public class TripService {

    private static final String ACTIVE_TRIP_KEY = "activeTripId";
    private static final String NO_ACTIVE_TRIP = "";

    private final Logger log;
    private final TripRepository tripRepository;
    private final BoatRepository boatRepository;
    private final StateStore stateStore;

    public TripService(
            LoggerFactory loggerFactory,
            TripRepository tripRepository,
            BoatRepository boatRepository,
            StateStore stateStore) {
        this.log = loggerFactory.getLogger(TripService.class);
        this.tripRepository = tripRepository;
        this.boatRepository = boatRepository;
        this.stateStore = stateStore;
    }

    public Trip startTrip(BoatId boatId) {
        Boat boat = boatRepository.findById(boatId)
                .orElseThrow(() -> new BoatNotFoundException(boatId));

        if (tripRepository.findActiveByBoat(boatId).isPresent()) {
            log.warn("Attempted to start a trip for boat {} which already has one active", boatId);
            throw new TripAlreadyActiveException(boatId);
        }

        Trip trip = new Trip(TripId.generate(), boatId, boat.tenantId());
        tripRepository.save(trip);
        cacheActiveTripId(boatId, trip.id());

        log.info("Started trip {} for boat {}", trip.id(), boatId);
        return trip;
    }

    public Trip endTrip(BoatId boatId) {
        Trip trip = tripRepository.findActiveByBoat(boatId)
                .orElseThrow(() -> new NoActiveTripException(boatId));

        trip.complete();
        tripRepository.save(trip);
        cacheNoActiveTrip(boatId);

        log.info("Ended trip {} for boat {}", trip.id(), boatId);
        return trip;
    }

    public Optional<Trip> getActiveTrip(BoatId boatId) {
        return tripRepository.findActiveByBoat(boatId);
    }

    public Optional<TripId> getActiveTripId(BoatId boatId) {
        Optional<StateStore.TimestampedValue<String>> cached =
                stateStore.get(boatId, ACTIVE_TRIP_KEY, String.class);

        if (cached.isPresent()) {
            String value = cached.get().value();
            return NO_ACTIVE_TRIP.equals(value) ? Optional.empty() : Optional.of(TripId.of(value));
        }

        Optional<Trip> activeTrip = tripRepository.findActiveByBoat(boatId);
        if (activeTrip.isPresent()) {
            cacheActiveTripId(boatId, activeTrip.get().id());
            return Optional.of(activeTrip.get().id());
        }

        cacheNoActiveTrip(boatId);
        return Optional.empty();
    }

    private void cacheActiveTripId(BoatId boatId, TripId tripId) {
        stateStore.put(boatId, ACTIVE_TRIP_KEY, tripId.value(), Instant.now());
    }

    private void cacheNoActiveTrip(BoatId boatId) {
        stateStore.put(boatId, ACTIVE_TRIP_KEY, NO_ACTIVE_TRIP, Instant.now());
    }
}
