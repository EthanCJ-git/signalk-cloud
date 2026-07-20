package com.myboat.signalk.domain.model.trip;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.TenantId;

import java.time.Instant;
import java.util.Objects;

public class Trip {
    private final TripId id;
    private final BoatId boatId;
    private final TenantId tenantId;
    private TripStatus status;
    private final Instant startedAt;
    private Instant endedAt;

    public Trip(TripId id, BoatId boatId, TenantId tenantId) {
        this.id = Objects.requireNonNull(id);
        this.boatId = Objects.requireNonNull(boatId);
        this.tenantId = Objects.requireNonNull(tenantId);
        this.status = TripStatus.ACTIVE;
        this.startedAt = Instant.now();
    }

    // Reconstitution constructor
    public Trip(
            TripId id,
            BoatId boatId,
            TenantId tenantId,
            TripStatus status,
            Instant startedAt,
            Instant endedAt) {
        this.id = id;
        this.boatId = boatId;
        this.tenantId = tenantId;
        this.status = status;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
    }

    public void complete() {
        this.status = TripStatus.COMPLETED;
        this.endedAt = Instant.now();
    }

    public boolean isActive() {
        return status == TripStatus.ACTIVE;
    }

    // Getters
    public TripId id() { return id; }
    public BoatId boatId() { return boatId; }
    public TenantId tenantId() { return tenantId; }
    public TripStatus status() { return status; }
    public Instant startedAt() { return startedAt; }
    public Instant endedAt() { return endedAt; }
}
