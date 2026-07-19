package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.AuthorizationService;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CreateCheckoutUseCase {

    private final SubscriptionService subscriptionService;
    private final AuthorizationService authorizationService;

    @Inject
    public CreateCheckoutUseCase(SubscriptionService subscriptionService, AuthorizationService authorizationService) {
        this.subscriptionService = subscriptionService;
        this.authorizationService = authorizationService;
    }

    public String execute(Input input) {
        UserId userId = UserId.of(input.userId());
        authorizationService.requireCanManageBilling(userId);

        return subscriptionService.createCheckoutSession(
                userId,
                SubscriptionTier.valueOf(input.tier()),
                input.successUrl(),
                input.cancelUrl()
        );
    }

    public record Input(String userId, String tier, String successUrl, String cancelUrl) {}
}
