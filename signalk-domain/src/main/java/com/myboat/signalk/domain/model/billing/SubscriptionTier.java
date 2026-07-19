package com.myboat.signalk.domain.model.billing;

import java.time.Duration;

public enum SubscriptionTier {
    FREE(0, 1, 1, Duration.ofDays(7), false, false, false),
    BASIC(999, 2, 3, Duration.ofDays(90), true, false, false),
    PRO(2499, 5, 10, Duration.ofDays(365), true, true, true),
    UNLIMITED(4999, Integer.MAX_VALUE, Integer.MAX_VALUE, Duration.ofDays(365 * 3), true, true, true);

    private final int priceInCents;
    private final int maxBoats;
    private final int maxUsers;
    private final Duration dataRetention;
    private final boolean historicalCharts;
    private final boolean polarGeneration;
    private final boolean alerts;

    SubscriptionTier(
            int priceInCents,
            int maxBoats,
            int maxUsers,
            Duration dataRetention,
            boolean historicalCharts,
            boolean polarGeneration,
            boolean alerts) {
        this.priceInCents = priceInCents;
        this.maxBoats = maxBoats;
        this.maxUsers = maxUsers;
        this.dataRetention = dataRetention;
        this.historicalCharts = historicalCharts;
        this.polarGeneration = polarGeneration;
        this.alerts = alerts;
    }

    public int priceInCents() { return priceInCents; }
    public int maxBoats() { return maxBoats; }
    public int maxUsers() { return maxUsers; }
    public Duration dataRetention() { return dataRetention; }
    public boolean hasHistoricalCharts() { return historicalCharts; }
    public boolean hasPolarGeneration() { return polarGeneration; }
    public boolean hasAlerts() { return alerts; }
}
