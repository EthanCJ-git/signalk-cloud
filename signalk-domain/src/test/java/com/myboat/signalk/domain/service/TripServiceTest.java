package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.exception.BoatNotFoundException;
import com.myboat.signalk.domain.exception.NoActiveTripException;
import com.myboat.signalk.domain.exception.TripAlreadyActiveException;
import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.trip.Trip;
import com.myboat.signalk.domain.model.trip.TripId;
import com.myboat.signalk.domain.model.trip.TripStatus;
import com.myboat.signalk.domain.port.outbound.BoatRepository;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.StateStore;
import com.myboat.signalk.domain.port.outbound.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TripServiceTest {

    private static final BoatId BOAT_ID = BoatId.of("boat-1");
    private static final TenantId TENANT_ID = TenantId.of("org_1");

    private final TripRepository tripRepository = mock(TripRepository.class);
    private final BoatRepository boatRepository = mock(BoatRepository.class);
    private final StateStore stateStore = mock(StateStore.class);
    private TripService service;

    @BeforeEach
    void setUp() {
        LoggerFactory loggerFactory = mock(LoggerFactory.class);
        when(loggerFactory.getLogger(any(Class.class))).thenReturn(mock(Logger.class));
        service = new TripService(loggerFactory, tripRepository, boatRepository, stateStore);

        when(boatRepository.findById(BOAT_ID))
                .thenReturn(Optional.of(new Boat(BOAT_ID, TENANT_ID, "Serenity", "SN-1")));
    }

    @Test
    void startTripCreatesAnActiveTripAndCachesIt() {
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.empty());

        Trip trip = service.startTrip(BOAT_ID);

        assertThat(trip.boatId()).isEqualTo(BOAT_ID);
        assertThat(trip.tenantId()).isEqualTo(TENANT_ID);
        assertThat(trip.isActive()).isTrue();
        verify(tripRepository).save(trip);
        verify(stateStore).put(eq(BOAT_ID), eq("activeTripId"), eq(trip.id().value()), any(Instant.class));
    }

    @Test
    void startTripRejectsWhenBoatAlreadyHasAnActiveTrip() {
        Trip existing = new Trip(TripId.generate(), BOAT_ID, TENANT_ID);
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.startTrip(BOAT_ID))
                .isInstanceOf(TripAlreadyActiveException.class);

        verify(tripRepository, never()).save(any());
    }

    @Test
    void startTripRejectsUnknownBoat() {
        BoatId unknownBoat = BoatId.of("boat-missing");
        when(boatRepository.findById(unknownBoat)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.startTrip(unknownBoat))
                .isInstanceOf(BoatNotFoundException.class);
    }

    @Test
    void endTripCompletesTheActiveTripAndClearsTheCache() {
        Trip active = new Trip(TripId.generate(), BOAT_ID, TENANT_ID);
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.of(active));

        Trip ended = service.endTrip(BOAT_ID);

        assertThat(ended.status()).isEqualTo(TripStatus.COMPLETED);
        assertThat(ended.endedAt()).isNotNull();
        verify(tripRepository).save(active);
        verify(stateStore).put(eq(BOAT_ID), eq("activeTripId"), eq(""), any(Instant.class));
    }

    @Test
    void endTripRejectsWhenNoTripIsActive() {
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.endTrip(BOAT_ID))
                .isInstanceOf(NoActiveTripException.class);
    }

    @Test
    void getActiveTripIdReturnsFromCacheWithoutHittingTheRepository() {
        when(stateStore.get(BOAT_ID, "activeTripId", String.class))
                .thenReturn(Optional.of(new StateStore.TimestampedValue<>("trip-cached", Instant.now())));

        Optional<TripId> result = service.getActiveTripId(BOAT_ID);

        assertThat(result).contains(TripId.of("trip-cached"));
        verify(tripRepository, never()).findActiveByBoat(any());
    }

    @Test
    void getActiveTripIdTreatsCachedSentinelAsNoActiveTrip() {
        when(stateStore.get(BOAT_ID, "activeTripId", String.class))
                .thenReturn(Optional.of(new StateStore.TimestampedValue<>("", Instant.now())));

        Optional<TripId> result = service.getActiveTripId(BOAT_ID);

        assertThat(result).isEmpty();
        verify(tripRepository, never()).findActiveByBoat(any());
    }

    @Test
    void getActiveTripIdFallsBackToRepositoryOnColdCacheAndPopulatesIt() {
        when(stateStore.get(BOAT_ID, "activeTripId", String.class)).thenReturn(Optional.empty());
        Trip active = new Trip(TripId.generate(), BOAT_ID, TENANT_ID);
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.of(active));

        Optional<TripId> result = service.getActiveTripId(BOAT_ID);

        assertThat(result).contains(active.id());
        verify(stateStore).put(eq(BOAT_ID), eq("activeTripId"), eq(active.id().value()), any(Instant.class));
    }

    @Test
    void getActiveTripIdCachesSentinelWhenRepositoryHasNoActiveTrip() {
        when(stateStore.get(BOAT_ID, "activeTripId", String.class)).thenReturn(Optional.empty());
        when(tripRepository.findActiveByBoat(BOAT_ID)).thenReturn(Optional.empty());

        Optional<TripId> result = service.getActiveTripId(BOAT_ID);

        assertThat(result).isEmpty();
        verify(stateStore).put(eq(BOAT_ID), eq("activeTripId"), eq(""), any(Instant.class));
    }
}
