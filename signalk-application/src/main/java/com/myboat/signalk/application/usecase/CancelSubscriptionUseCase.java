package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CancelSubscriptionUseCase {

    private final SubscriptionService subscriptionService;
    private final AuthorizationService authorizationService;

    @Inject
    public CancelSubscriptionUseCase(SubscriptionService subscriptionService, AuthorizationService authorizationService) {
        this.subscriptionService = subscriptionService;
        this.authorizationService = authorizationService;
    }

    public void execute(String userId, boolean immediately) {
        UserId user = UserId.of(userId);
        authorizationService.requireCanManageBilling(user);
        subscriptionService.cancelSubscription(user, immediately);
    }
}
