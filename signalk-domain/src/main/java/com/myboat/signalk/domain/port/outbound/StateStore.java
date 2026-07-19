package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.BoatId;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

public interface StateStore {
    <T> void put(BoatId boatId, String key, T value, Instant timestamp);
    <T> Optional<TimestampedValue<T>> get(BoatId boatId, String key, Class<T> type);
    <T> Optional<T> getIfFresherThan(BoatId boatId, String key, Class<T> type, Duration maxAge);

    record TimestampedValue<T>(T value, Instant timestamp) {}
}
