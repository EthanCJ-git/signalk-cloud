package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;

public class UserLimitExceededException extends DomainException {
    public UserLimitExceededException(SubscriptionTier tier) {
        super("User limit exceeded for tier: " + tier + " (max: " + tier.maxUsers() + ")");
    }
}
