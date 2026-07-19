package com.myboat.signalk.domain.model.boat;

import java.util.Objects;
import java.util.UUID;

public final class BoatId {
    private final String value;

    private BoatId(String value) {
        this.value = Objects.requireNonNull(value);
    }

    public static BoatId of(String value) {
        return new BoatId(value);
    }

    public static BoatId generate() {
        return new BoatId("boat-" + UUID.randomUUID());
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BoatId boatId = (BoatId) o;
        return Objects.equals(value, boatId.value);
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
