package com.myboat.signalk.domain.model.trip;

import java.util.Objects;
import java.util.UUID;

public final class TripId {
    private final String value;

    private TripId(String value) {
        this.value = Objects.requireNonNull(value);
    }

    public static TripId of(String value) {
        return new TripId(value);
    }

    public static TripId generate() {
        return new TripId("trip-" + UUID.randomUUID());
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TripId tripId = (TripId) o;
        return Objects.equals(value, tripId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
