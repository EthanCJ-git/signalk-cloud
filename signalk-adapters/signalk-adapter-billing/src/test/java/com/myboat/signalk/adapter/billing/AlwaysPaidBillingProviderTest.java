package com.myboat.signalk.adapter.billing;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class AlwaysPaidBillingProviderTest {

    private final AlwaysPaidBillingProvider provider = new AlwaysPaidBillingProvider();

    @Test
    void newOrganizationsStartOnTheTopTier() {
        assertThat(provider.initialTier()).isEqualTo(SubscriptionTier.UNLIMITED);
    }

    @Test
    void createCustomerRequiresNoExternalCall() {
        String customerId = provider.createCustomer("owner@example.com", "Acme Sailing", "tenant-1");

        assertThat(customerId).isNotBlank();
    }

    @Test
    void checkoutIsSkippedBecauseOrganizationIsAlreadyPaid() {
        Organization org = new Organization(TenantId.of("tenant-1"), "Acme Sailing", UserId.of("user-1"));

        BillingProvider.CheckoutSession session = provider.createCheckoutSession(
                org, SubscriptionTier.UNLIMITED, "https://app.example.com/success", "https://app.example.com/cancel");

        assertThat(session.url()).isEqualTo("https://app.example.com/success");
    }

    @Test
    void portalSessionReturnsDirectlyToCaller() {
        BillingProvider.PortalSession session = provider.createPortalSession("cus_1", "https://app.example.com/account");

        assertThat(session.url()).isEqualTo("https://app.example.com/account");
    }

    @Test
    void cancelSubscriptionIsANoOp() {
        assertThatCode(() -> provider.cancelSubscription("sub_unknown", true)).doesNotThrowAnyException();
        assertThatCode(() -> provider.cancelSubscription("sub_unknown", false)).doesNotThrowAnyException();
    }

    @Test
    void getSubscriptionAlwaysReportsActiveEvenForAnUnknownId() {
        BillingProvider.SubscriptionDetails details = provider.getSubscription("sub_never_created");

        assertThat(details.status()).isEqualTo("active");
        assertThat(details.cancelAt()).isNull();
        assertThat(details.currentPeriodEnd()).isGreaterThan(details.currentPeriodStart());
    }
}
