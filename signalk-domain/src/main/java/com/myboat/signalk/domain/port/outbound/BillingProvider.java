package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;

public interface BillingProvider {
    SubscriptionTier initialTier();

    String createCustomer(String email, String name, String organizationId);

    CheckoutSession createCheckoutSession(
            Organization organization,
            SubscriptionTier tier,
            String successUrl,
            String cancelUrl);

    PortalSession createPortalSession(String customerId, String returnUrl);

    void cancelSubscription(String subscriptionId, boolean immediately);

    SubscriptionDetails getSubscription(String subscriptionId);

    record CheckoutSession(String sessionId, String url) {}

    record PortalSession(String url) {}

    record SubscriptionDetails(
            String id,
            String status,
            String priceId,
            long currentPeriodStart,
            long currentPeriodEnd,
            Long cancelAt
    ) {}
}
