package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CreateBillingPortalUseCase {

    private final SubscriptionService subscriptionService;

    @Inject
    public CreateBillingPortalUseCase(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    public String execute(String userId, String returnUrl) {
        return subscriptionService.createBillingPortalSession(UserId.of(userId), returnUrl);
    }
}
