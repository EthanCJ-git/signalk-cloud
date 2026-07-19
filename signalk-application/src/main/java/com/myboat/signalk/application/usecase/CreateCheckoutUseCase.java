package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.service.SubscriptionService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class CreateCheckoutUseCase {

    private final SubscriptionService subscriptionService;

    @Inject
    public CreateCheckoutUseCase(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    public String execute(Input input) {
        return subscriptionService.createCheckoutSession(
                UserId.of(input.userId()),
                SubscriptionTier.valueOf(input.tier()),
                input.successUrl(),
                input.cancelUrl()
        );
    }

    public record Input(String userId, String tier, String successUrl, String cancelUrl) {}
}
