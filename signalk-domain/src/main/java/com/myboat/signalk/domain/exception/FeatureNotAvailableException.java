package com.myboat.signalk.domain.exception;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Feature;

public class FeatureNotAvailableException extends DomainException {
    public FeatureNotAvailableException(Feature feature, SubscriptionTier currentTier) {
        super("Feature " + feature + " not available on tier: " + currentTier);
    }
}
