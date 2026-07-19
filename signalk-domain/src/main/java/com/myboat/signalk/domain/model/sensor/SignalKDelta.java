package com.myboat.signalk.domain.model.sensor;

import com.myboat.signalk.domain.model.boat.BoatId;

import java.time.Instant;

public record SignalKDelta(
        String context,
        String path,
        Object value,
        Instant timestamp,
        String source
) {
    public SensorReading toSensorReading(BoatId boatId) {
        double numericValue = 0.0;
        if (value instanceof Number number) {
            numericValue = number.doubleValue();
        }
        return new SensorReading(boatId, path, timestamp, numericValue, source);
    }
}
