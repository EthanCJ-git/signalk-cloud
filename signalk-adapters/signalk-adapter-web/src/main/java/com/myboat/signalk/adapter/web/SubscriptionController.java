package com.myboat.signalk.adapter.web;

import com.myboat.signalk.application.auth.UserPrincipal;
import com.myboat.signalk.application.usecase.*;
import com.myboat.signalk.domain.service.SubscriptionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/api/subscription")
public class SubscriptionController {

    private final GetSubscriptionUseCase getSubscriptionUseCase;
    private final CreateCheckoutUseCase createCheckoutUseCase;
    private final CreateBillingPortalUseCase createBillingPortalUseCase;
    private final CancelSubscriptionUseCase cancelSubscriptionUseCase;

    public SubscriptionController(
            GetSubscriptionUseCase getSubscriptionUseCase,
            CreateCheckoutUseCase createCheckoutUseCase,
            CreateBillingPortalUseCase createBillingPortalUseCase,
            CancelSubscriptionUseCase cancelSubscriptionUseCase) {
        this.getSubscriptionUseCase = getSubscriptionUseCase;
        this.createCheckoutUseCase = createCheckoutUseCase;
        this.createBillingPortalUseCase = createBillingPortalUseCase;
        this.cancelSubscriptionUseCase = cancelSubscriptionUseCase;
    }

    @GetMapping
    public ResponseEntity<SubscriptionResponse> getSubscription(
            @AuthenticationPrincipal UserPrincipal principal) {

        SubscriptionService.SubscriptionInfo info = getSubscriptionUseCase.execute(principal.userId());
        return ResponseEntity.ok(SubscriptionResponse.from(info));
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> createCheckout(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CheckoutRequest request) {

        String checkoutUrl = createCheckoutUseCase.execute(
                new CreateCheckoutUseCase.Input(
                        principal.userId(),
                        request.tier(),
                        request.successUrl(),
                        request.cancelUrl()
                )
        );

        return ResponseEntity.ok(new CheckoutResponse(checkoutUrl));
    }

    @PostMapping("/portal")
    public ResponseEntity<PortalResponse> createPortal(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody PortalRequest request) {

        String portalUrl = createBillingPortalUseCase.execute(principal.userId(), request.returnUrl());
        return ResponseEntity.ok(new PortalResponse(portalUrl));
    }

    @PostMapping("/cancel")
    public ResponseEntity<Void> cancelSubscription(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CancelRequest request) {

        cancelSubscriptionUseCase.execute(principal.userId(), request.immediately());
        return ResponseEntity.ok().build();
    }

    // DTOs
    public record SubscriptionResponse(
            String tier,
            String status,
            int maxBoats,
            int maxUsers,
            boolean historicalCharts,
            boolean polarGeneration,
            boolean alerts,
            Instant currentPeriodEnd,
            Instant cancelAt
    ) {
        public static SubscriptionResponse from(SubscriptionService.SubscriptionInfo info) {
            return new SubscriptionResponse(
                    info.tier().name(),
                    info.status().name(),
                    info.maxBoats(),
                    info.maxUsers(),
                    info.historicalCharts(),
                    info.polarGeneration(),
                    info.alerts(),
                    info.currentPeriodEnd(),
                    info.cancelAt()
            );
        }
    }

    public record CheckoutRequest(String tier, String successUrl, String cancelUrl) {}
    public record CheckoutResponse(String checkoutUrl) {}

    public record PortalRequest(String returnUrl) {}
    public record PortalResponse(String portalUrl) {}

    public record CancelRequest(boolean immediately) {}
}
