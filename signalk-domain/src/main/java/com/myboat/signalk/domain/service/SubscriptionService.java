package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.OrganizationNotFoundException;
import com.myboat.signalk.domain.model.billing.SubscriptionStatus;
import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.BillingProvider;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.OrganizationRepository;

import java.time.Instant;

public class SubscriptionService {

    private final Logger log;
    private final OrganizationRepository organizationRepository;
    private final BillingProvider billingProvider;

    public SubscriptionService(
            LoggerFactory loggerFactory,
            OrganizationRepository organizationRepository,
            BillingProvider billingProvider) {
        this.log = loggerFactory.getLogger(SubscriptionService.class);
        this.organizationRepository = organizationRepository;
        this.billingProvider = billingProvider;
    }

    public SubscriptionInfo getSubscription(UserId userId) {
        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new OrganizationNotFoundException(TenantId.of("unknown")));

        return new SubscriptionInfo(
                org.tier(),
                org.status(),
                org.tier().maxBoats(),
                org.tier().maxUsers(),
                org.tier().hasHistoricalCharts(),
                org.tier().hasPolarGeneration(),
                org.tier().hasAlerts(),
                org.currentPeriodEnd(),
                org.cancelAt()
        );
    }

    public String createCheckoutSession(UserId userId, SubscriptionTier tier, String successUrl, String cancelUrl) {
        log.debug("Creating checkout session for user {} with tier {}", userId, tier);

        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new OrganizationNotFoundException(TenantId.of("unknown")));

        BillingProvider.CheckoutSession session = billingProvider.createCheckoutSession(
                org, tier, successUrl, cancelUrl);

        log.info("Created checkout session for user {}", userId);
        return session.url();
    }

    public String createBillingPortalSession(UserId userId, String returnUrl) {
        log.debug("Creating billing portal session for user {}", userId);

        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new OrganizationNotFoundException(TenantId.of("unknown")));

        if (org.billingCustomerId() == null) {
            throw new IllegalStateException("No billing customer found");
        }

        BillingProvider.PortalSession session = billingProvider.createPortalSession(
                org.billingCustomerId(), returnUrl);

        return session.url();
    }

    public void handleSubscriptionUpdated(
            String billingCustomerId,
            String billingSubscriptionId,
            SubscriptionTier tier,
            SubscriptionStatus status,
            Instant periodStart,
            Instant periodEnd,
            Instant cancelAt) {

        log.debug("Handling subscription update for customer {}", billingCustomerId);

        Organization org = organizationRepository.findByBillingCustomerId(billingCustomerId)
                .orElseThrow(() -> new IllegalStateException("Organization not found for customer: " + billingCustomerId));

        org.updateSubscription(tier, status, billingSubscriptionId, periodStart, periodEnd, cancelAt);
        organizationRepository.save(org);

        log.info("Updated subscription for organization {} to tier {} with status {}",
                org.id(), tier, status);
    }

    public void cancelSubscription(UserId userId, boolean immediately) {
        log.debug("Canceling subscription for user {} (immediately: {})", userId, immediately);

        Organization org = organizationRepository.findByUserId(userId)
                .orElseThrow(() -> new OrganizationNotFoundException(TenantId.of("unknown")));

        if (org.billingSubscriptionId() == null) {
            throw new IllegalStateException("No active subscription");
        }

        billingProvider.cancelSubscription(org.billingSubscriptionId(), immediately);
        log.info("Canceled subscription for user {}", userId);
    }

    public record SubscriptionInfo(
            SubscriptionTier tier,
            SubscriptionStatus status,
            int maxBoats,
            int maxUsers,
            boolean historicalCharts,
            boolean polarGeneration,
            boolean alerts,
            Instant currentPeriodEnd,
            Instant cancelAt
    ) {}
}
