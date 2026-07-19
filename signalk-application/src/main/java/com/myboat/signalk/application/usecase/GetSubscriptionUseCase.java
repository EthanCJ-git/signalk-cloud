package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class GetSubscriptionUseCase {

    private final SubscriptionService subscriptionService;

    @Inject
    public GetSubscriptionUseCase(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    public SubscriptionService.SubscriptionInfo execute(String userId) {
        return subscriptionService.getSubscription(UserId.of(userId));
    }
}
