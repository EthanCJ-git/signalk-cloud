package com.myboat.signalk.domain.model.sensor;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.trip.TripId;

import java.time.Instant;
import java.util.Objects;

public record SensorReading(
        BoatId boatId,
        String path,
        Instant timestamp,
        double value,
        String source,
        TripId tripId
) {
    public SensorReading {
        Objects.requireNonNull(boatId);
        Objects.requireNonNull(path);
        Objects.requireNonNull(timestamp);
    }

    public SensorReading(BoatId boatId, String path, Instant timestamp, double value, String source) {
        this(boatId, path, timestamp, value, source, null);
    }

    public SensorReading withTripId(TripId tripId) {
        return new SensorReading(boatId, path, timestamp, value, source, tripId);
    }
}
