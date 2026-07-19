package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;

public class BoatLimitExceededException extends DomainException {
    public BoatLimitExceededException(SubscriptionTier tier) {
        super("Boat limit exceeded for tier: " + tier + " (max: " + tier.maxBoats() + ")");
    }
}
