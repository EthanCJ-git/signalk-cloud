package com.myboat.signalk.domain.model.tenant;

import com.myboat.signalk.domain.model.billing.SubscriptionStatus;
import com.myboat.signalk.domain.model.billing.SubscriptionTier;

import java.time.Instant;
import java.util.Objects;

public class Organization {
    private final TenantId id;
    private String name;
    private final UserId ownerUserId;
    private final Instant createdAt;

    // Subscription state
    private SubscriptionTier tier;
    private SubscriptionStatus status;
    private String billingCustomerId;
    private String billingSubscriptionId;
    private Instant currentPeriodStart;
    private Instant currentPeriodEnd;
    private Instant cancelAt;

    public Organization(TenantId id, String name, UserId ownerUserId) {
        this(id, name, ownerUserId, SubscriptionTier.FREE);
    }

    public Organization(TenantId id, String name, UserId ownerUserId, SubscriptionTier initialTier) {
        this.id = Objects.requireNonNull(id);
        this.name = Objects.requireNonNull(name);
        this.ownerUserId = Objects.requireNonNull(ownerUserId);
        this.createdAt = Instant.now();
        this.tier = Objects.requireNonNull(initialTier);
        this.status = SubscriptionStatus.ACTIVE;
    }

    // Reconstitution constructor for persistence
    public Organization(
            TenantId id,
            String name,
            UserId ownerUserId,
            Instant createdAt,
            SubscriptionTier tier,
            SubscriptionStatus status,
            String billingCustomerId,
            String billingSubscriptionId,
            Instant currentPeriodStart,
            Instant currentPeriodEnd,
            Instant cancelAt) {
        this.id = id;
        this.name = name;
        this.ownerUserId = ownerUserId;
        this.createdAt = createdAt;
        this.tier = tier;
        this.status = status;
        this.billingCustomerId = billingCustomerId;
        this.billingSubscriptionId = billingSubscriptionId;
        this.currentPeriodStart = currentPeriodStart;
        this.currentPeriodEnd = currentPeriodEnd;
        this.cancelAt = cancelAt;
    }

    public boolean isActive() {
        return status == SubscriptionStatus.ACTIVE || status == SubscriptionStatus.TRIALING;
    }

    public boolean canAddBoat(int currentBoatCount) {
        return isActive() && currentBoatCount < tier.maxBoats();
    }

    public boolean canAddUser(int currentUserCount) {
        return isActive() && currentUserCount < tier.maxUsers();
    }

    public boolean hasFeature(Feature feature) {
        if (!isActive()) return false;

        return switch (feature) {
            case LIVE_DATA -> true;
            case HISTORICAL_CHARTS -> tier.hasHistoricalCharts();
            case POLAR_GENERATION -> tier.hasPolarGeneration();
            case ALERTS -> tier.hasAlerts();
        };
    }

    public void updateSubscription(
            SubscriptionTier tier,
            SubscriptionStatus status,
            String billingSubscriptionId,
            Instant periodStart,
            Instant periodEnd,
            Instant cancelAt) {
        this.tier = tier;
        this.status = status;
        this.billingSubscriptionId = billingSubscriptionId;
        this.currentPeriodStart = periodStart;
        this.currentPeriodEnd = periodEnd;
        this.cancelAt = cancelAt;
    }

    public void setBillingCustomerId(String billingCustomerId) {
        this.billingCustomerId = billingCustomerId;
    }

    // Getters
    public TenantId id() { return id; }
    public String name() { return name; }
    public UserId ownerUserId() { return ownerUserId; }
    public Instant createdAt() { return createdAt; }
    public SubscriptionTier tier() { return tier; }
    public SubscriptionStatus status() { return status; }
    public String billingCustomerId() { return billingCustomerId; }
    public String billingSubscriptionId() { return billingSubscriptionId; }
    public Instant currentPeriodStart() { return currentPeriodStart; }
    public Instant currentPeriodEnd() { return currentPeriodEnd; }
    public Instant cancelAt() { return cancelAt; }
}
