package com.myboat.signalk.adapter.billing;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock billing provider for development and testing.
 * Replace with StripeBillingProvider for production.
 */
@Component
public class MockBillingProvider implements BillingProvider {

    private static final Logger log = LoggerFactory.getLogger(MockBillingProvider.class);

    private final Map<String, MockCustomer> customers = new ConcurrentHashMap<>();
    private final Map<String, MockSubscription> subscriptions = new ConcurrentHashMap<>();

    @Override
    public SubscriptionTier initialTier() {
        return SubscriptionTier.FREE;
    }

    @Override
    public String createCustomer(String email, String name, String organizationId) {
        String customerId = "cus_mock_" + UUID.randomUUID().toString().substring(0, 8);

        MockCustomer customer = new MockCustomer(customerId, email, name, organizationId);
        customers.put(customerId, customer);

        log.info("Mock: Created customer {} for organization {}", customerId, organizationId);
        return customerId;
    }

    @Override
    public CheckoutSession createCheckoutSession(
            Organization organization,
            SubscriptionTier tier,
            String successUrl,
            String cancelUrl) {

        String sessionId = "cs_mock_" + UUID.randomUUID().toString().substring(0, 8);

        // In a real implementation, this would redirect to Stripe
        // For mock, we'll create the subscription immediately
        String subscriptionId = createMockSubscription(organization.billingCustomerId(), tier);

        // Simulate checkout URL that would auto-complete
        String checkoutUrl = successUrl + "?session_id=" + sessionId + "&subscription_id=" + subscriptionId;

        log.info("Mock: Created checkout session {} for tier {} -> {}",
                sessionId, tier, checkoutUrl);

        return new CheckoutSession(sessionId, checkoutUrl);
    }

    @Override
    public PortalSession createPortalSession(String customerId, String returnUrl) {
        String portalUrl = returnUrl + "?portal=mock&customer=" + customerId;

        log.info("Mock: Created portal session for customer {}", customerId);

        return new PortalSession(portalUrl);
    }

    @Override
    public void cancelSubscription(String subscriptionId, boolean immediately) {
        MockSubscription subscription = subscriptions.get(subscriptionId);
        if (subscription != null) {
            if (immediately) {
                subscription.status = "canceled";
                subscription.cancelAt = Instant.now().getEpochSecond();
            } else {
                subscription.cancelAt = subscription.currentPeriodEnd;
            }
            log.info("Mock: Canceled subscription {} (immediately: {})", subscriptionId, immediately);
        }
    }

    @Override
    public SubscriptionDetails getSubscription(String subscriptionId) {
        MockSubscription subscription = subscriptions.get(subscriptionId);
        if (subscription == null) {
            throw new IllegalStateException("Subscription not found: " + subscriptionId);
        }

        return new SubscriptionDetails(
                subscription.id,
                subscription.status,
                subscription.priceId,
                subscription.currentPeriodStart,
                subscription.currentPeriodEnd,
                subscription.cancelAt
        );
    }

    // Helper method to simulate subscription creation
    private String createMockSubscription(String customerId, SubscriptionTier tier) {
        String subscriptionId = "sub_mock_" + UUID.randomUUID().toString().substring(0, 8);

        Instant now = Instant.now();
        Instant periodEnd = now.plus(30, ChronoUnit.DAYS);

        MockSubscription subscription = new MockSubscription();
        subscription.id = subscriptionId;
        subscription.customerId = customerId;
        subscription.status = "active";
        subscription.priceId = "price_mock_" + tier.name().toLowerCase();
        subscription.currentPeriodStart = now.getEpochSecond();
        subscription.currentPeriodEnd = periodEnd.getEpochSecond();
        subscription.tier = tier;

        subscriptions.put(subscriptionId, subscription);

        log.info("Mock: Created subscription {} for customer {} with tier {}",
                subscriptionId, customerId, tier);

        return subscriptionId;
    }

    // Method to simulate webhook events for testing
    public void simulateSubscriptionUpdate(String subscriptionId, String status) {
        MockSubscription subscription = subscriptions.get(subscriptionId);
        if (subscription != null) {
            subscription.status = status;
            log.info("Mock: Updated subscription {} status to {}", subscriptionId, status);
        }
    }

    public SubscriptionTier getTierForSubscription(String subscriptionId) {
        MockSubscription subscription = subscriptions.get(subscriptionId);
        return subscription != null ? subscription.tier : SubscriptionTier.FREE;
    }

    private static class MockCustomer {
        final String id;
        final String email;
        final String name;
        final String organizationId;

        MockCustomer(String id, String email, String name, String organizationId) {
            this.id = id;
            this.email = email;
            this.name = name;
            this.organizationId = organizationId;
        }
    }

    private static class MockSubscription {
        String id;
        String customerId;
        String status;
        String priceId;
        long currentPeriodStart;
        long currentPeriodEnd;
        Long cancelAt;
        SubscriptionTier tier;
    }
}
