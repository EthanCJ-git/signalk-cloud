package com.myboat.signalk.adapter.billing;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Default billing provider while real Stripe integration is pending.
 * Every organization is treated as fully paid from the moment it's created;
 * no external calls, no Stripe keys required. See MockBillingProvider for a
 * mock that instead simulates real tier-based checkout/cancel behavior.
 */
@Component
@Primary
public class AlwaysPaidBillingProvider implements BillingProvider {

    private static final Logger log = LoggerFactory.getLogger(AlwaysPaidBillingProvider.class);

    @Override
    public SubscriptionTier initialTier() {
        return SubscriptionTier.UNLIMITED;
    }

    @Override
    public String createCustomer(String email, String name, String organizationId) {
        String customerId = "cus_alwayspaid_" + organizationId;
        log.info("AlwaysPaid: Treating organization {} as customer {}", organizationId, customerId);
        return customerId;
    }

    @Override
    public CheckoutSession createCheckoutSession(
            Organization organization,
            SubscriptionTier tier,
            String successUrl,
            String cancelUrl) {

        String sessionId = "cs_alwayspaid_" + UUID.randomUUID().toString().substring(0, 8);
        log.info("AlwaysPaid: Organization {} is already fully paid, skipping checkout for tier {}",
                organization.id(), tier);
        return new CheckoutSession(sessionId, successUrl);
    }

    @Override
    public PortalSession createPortalSession(String customerId, String returnUrl) {
        log.info("AlwaysPaid: No billing to manage for customer {}", customerId);
        return new PortalSession(returnUrl);
    }

    @Override
    public void cancelSubscription(String subscriptionId, boolean immediately) {
        log.info("AlwaysPaid: Ignoring cancellation request for subscription {} (immediately: {})",
                subscriptionId, immediately);
    }

    @Override
    public SubscriptionDetails getSubscription(String subscriptionId) {
        Instant now = Instant.now();
        Instant periodEnd = now.plus(3650, ChronoUnit.DAYS);

        return new SubscriptionDetails(
                subscriptionId,
                "active",
                "price_alwayspaid_unlimited",
                now.getEpochSecond(),
                periodEnd.getEpochSecond(),
                null
        );
    }
}
