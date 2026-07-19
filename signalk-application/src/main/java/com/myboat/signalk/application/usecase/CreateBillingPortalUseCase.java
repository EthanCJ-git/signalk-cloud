package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CreateBillingPortalUseCase {

    private final SubscriptionService subscriptionService;
    private final AuthorizationService authorizationService;

    @Inject
    public CreateBillingPortalUseCase(SubscriptionService subscriptionService, AuthorizationService authorizationService) {
        this.subscriptionService = subscriptionService;
        this.authorizationService = authorizationService;
    }

    public String execute(String userId, String returnUrl) {
        UserId user = UserId.of(userId);
        authorizationService.requireCanManageBilling(user);
        return subscriptionService.createBillingPortalSession(user, returnUrl);
    }
}
