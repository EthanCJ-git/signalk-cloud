package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.OrganizationMemberRepository;
import com.myboat.signalk.domain.port.outbound.OrganizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OrganizationServiceTest {

    private final OrganizationRepository organizationRepository = mock(OrganizationRepository.class);
    private final OrganizationMemberRepository memberRepository = mock(OrganizationMemberRepository.class);
    private final BillingProvider billingProvider = mock(BillingProvider.class);
    private OrganizationService service;

    @BeforeEach
    void setUp() {
        LoggerFactory loggerFactory = mock(LoggerFactory.class);
        when(loggerFactory.getLogger(any(Class.class))).thenReturn(mock(Logger.class));
        when(billingProvider.createCustomer(any(), any(), any())).thenReturn("cus_1");
        service = new OrganizationService(loggerFactory, organizationRepository, memberRepository, billingProvider);
    }

    @Test
    void newOrganizationStartsOnWhateverTierTheBillingProviderReports() {
        when(billingProvider.initialTier()).thenReturn(SubscriptionTier.UNLIMITED);

        Organization org = service.createOrganization("Acme Sailing", UserId.of("user-1"), "owner@example.com");

        assertThat(org.tier()).isEqualTo(SubscriptionTier.UNLIMITED);
    }

    @Test
    void newOrganizationStartsFreeWhenBillingProviderRequiresCheckout() {
        when(billingProvider.initialTier()).thenReturn(SubscriptionTier.FREE);

        Organization org = service.createOrganization("Acme Sailing", UserId.of("user-1"), "owner@example.com");

        assertThat(org.tier()).isEqualTo(SubscriptionTier.FREE);
    }
}
