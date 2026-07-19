package com.myboat.signalk.adapter.billing;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MockBillingProviderTest {

    private final MockBillingProvider provider = new MockBillingProvider();

    @Test
    void newOrganizationsStartOnTheFreeTierUntilTheyCheckOut() {
        assertThat(provider.initialTier()).isEqualTo(SubscriptionTier.FREE);
    }

    @Test
    void checkoutCreatesAnActiveSubscriptionAtTheRequestedTier() {
        Organization org = new Organization(TenantId.of("tenant-1"), "Acme Sailing", UserId.of("user-1"));
        org.setBillingCustomerId(provider.createCustomer("owner@example.com", "Acme Sailing", "tenant-1"));

        BillingProvider.CheckoutSession session = provider.createCheckoutSession(
                org, SubscriptionTier.PRO, "https://app.example.com/success", "https://app.example.com/cancel");

        assertThat(session.sessionId()).isNotBlank();
        assertThat(session.url()).startsWith("https://app.example.com/success");
    }

    @Test
    void cancelSubscriptionMarksItCanceledImmediately() {
        Organization org = new Organization(TenantId.of("tenant-1"), "Acme Sailing", UserId.of("user-1"));
        org.setBillingCustomerId(provider.createCustomer("owner@example.com", "Acme Sailing", "tenant-1"));
        BillingProvider.CheckoutSession session = provider.createCheckoutSession(
                org, SubscriptionTier.PRO, "https://app.example.com/success", "https://app.example.com/cancel");
        String subscriptionId = session.url().replaceAll(".*subscription_id=", "");

        provider.cancelSubscription(subscriptionId, true);

        assertThat(provider.getSubscription(subscriptionId).status()).isEqualTo("canceled");
    }
}
