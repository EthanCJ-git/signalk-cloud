package com.myboat.signalk.adapter.web;

import com.myboat.signalk.application.auth.UserPrincipal;
import com.myboat.signalk.application.usecase.EndTripUseCase;
import com.myboat.signalk.application.usecase.GetActiveTripUseCase;
import com.myboat.signalk.application.usecase.StartTripUseCase;
import com.myboat.signalk.domain.model.trip.Trip;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/boats/{boatId}/trips")
public class TripController {

    private final StartTripUseCase startTripUseCase;
    private final EndTripUseCase endTripUseCase;
    private final GetActiveTripUseCase getActiveTripUseCase;

    public TripController(
            StartTripUseCase startTripUseCase,
            EndTripUseCase endTripUseCase,
            GetActiveTripUseCase getActiveTripUseCase) {
        this.startTripUseCase = startTripUseCase;
        this.endTripUseCase = endTripUseCase;
        this.getActiveTripUseCase = getActiveTripUseCase;
    }

    @PostMapping("/active")
    public ResponseEntity<TripResponse> startTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String boatId) {

        Trip trip = startTripUseCase.execute(principal.userId(), boatId);
        return ResponseEntity.ok(TripResponse.from(trip));
    }

    @DeleteMapping("/active")
    public ResponseEntity<TripResponse> endTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String boatId) {

        Trip trip = endTripUseCase.execute(principal.userId(), boatId);
        return ResponseEntity.ok(TripResponse.from(trip));
    }

    @GetMapping("/active")
    public ResponseEntity<TripResponse> getActiveTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String boatId) {

        return getActiveTripUseCase.execute(principal.userId(), boatId)
                .map(trip -> ResponseEntity.ok(TripResponse.from(trip)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    // DTOs
    public record TripResponse(
            String id,
            String boatId,
            String status,
            String startedAt,
            String endedAt
    ) {
        public static TripResponse from(Trip trip) {
            return new TripResponse(
                    trip.id().value(),
                    trip.boatId().value(),
                    trip.status().name(),
                    trip.startedAt().toString(),
                    trip.endedAt() != null ? trip.endedAt().toString() : null
            );
        }
    }
}
