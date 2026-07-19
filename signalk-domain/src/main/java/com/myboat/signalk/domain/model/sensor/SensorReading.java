package com.myboat.signalk.domain.model.sensor;

import com.myboat.signalk.domain.model.boat.BoatId;

import java.time.Instant;
import java.util.Objects;

public record SensorReading(
        BoatId boatId,
        String path,
        Instant timestamp,
        double value,
        String source
) {
    public SensorReading {
        Objects.requireNonNull(boatId);
        Objects.requireNonNull(path);
        Objects.requireNonNull(timestamp);
    }
}
