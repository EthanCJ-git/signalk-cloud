package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CancelSubscriptionUseCase {

    private final SubscriptionService subscriptionService;

    @Inject
    public CancelSubscriptionUseCase(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    public void execute(String userId, boolean immediately) {
        subscriptionService.cancelSubscription(UserId.of(userId), immediately);
    }
}
