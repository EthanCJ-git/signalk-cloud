package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.sensor.TrueWind;
import com.myboat.signalk.domain.model.trip.TripId;
import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;
import com.myboat.signalk.domain.port.outbound.RealtimePublisher;
import com.myboat.signalk.domain.port.outbound.SensorDataRepository;
import com.myboat.signalk.domain.port.outbound.StateStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SensorDataServiceTest {

    private static final BoatId BOAT_ID = BoatId.of("boat-1");

    private final SensorDataRepository sensorDataRepository = mock(SensorDataRepository.class);
    private final RealtimePublisher realtimePublisher = mock(RealtimePublisher.class);
    private final TripService tripService = mock(TripService.class);
    private final FakeStateStore stateStore = new FakeStateStore();
    private SensorDataService service;

    @BeforeEach
    void setUp() {
        LoggerFactory loggerFactory = mock(LoggerFactory.class);
        when(loggerFactory.getLogger(any(Class.class))).thenReturn(mock(Logger.class));
        when(sensorDataRepository.save(any())).thenReturn(CompletableFuture.completedFuture(null));
        service = new SensorDataService(
                loggerFactory, sensorDataRepository, realtimePublisher, stateStore, new TrueWindCalculator(), tripService);
    }

    @Test
    void readingsAreNeverStoredWithoutAnActiveTrip() {
        when(tripService.getActiveTripId(BOAT_ID)).thenReturn(Optional.empty());

        SensorReading reading = new SensorReading(BOAT_ID, "navigation.speedOverGround", Instant.now(), 5.0, "gps");
        service.processReading(reading);

        verify(realtimePublisher).publishReading(reading);
        verify(sensorDataRepository, never()).save(any());
    }

    @Test
    void storedReadingsAreTaggedWithTheActiveTrip() {
        TripId tripId = TripId.generate();
        when(tripService.getActiveTripId(BOAT_ID)).thenReturn(Optional.of(tripId));

        SensorReading reading = new SensorReading(BOAT_ID, "navigation.speedOverGround", Instant.now(), 5.0, "gps");
        service.processReading(reading);

        ArgumentCaptor<SensorReading> captor = ArgumentCaptor.forClass(SensorReading.class);
        verify(sensorDataRepository).save(captor.capture());
        assertThat(captor.getValue().tripId()).isEqualTo(tripId);
        assertThat(captor.getValue().value()).isEqualTo(5.0);
    }

    @Test
    void trueWindIsCalculatedPublishedAndPersistedOnceAllInputsAreFresh() {
        TripId tripId = TripId.generate();
        when(tripService.getActiveTripId(BOAT_ID)).thenReturn(Optional.of(tripId));

        Instant now = Instant.now();
        service.processReading(new SensorReading(BOAT_ID, "navigation.speedThroughWater", now, 3.0, "log"));
        service.processReading(new SensorReading(BOAT_ID, "navigation.headingTrue", now, 0.0, "compass"));
        service.processReading(new SensorReading(BOAT_ID, "environment.wind.speedApparent", now, 8.0, "wind"));
        service.processReading(new SensorReading(BOAT_ID, "environment.wind.angleApparent", now, 1.0, "wind"));

        verify(realtimePublisher).publishTrueWind(eq(BOAT_ID), any(TrueWind.class));

        ArgumentCaptor<SensorReading> captor = ArgumentCaptor.forClass(SensorReading.class);
        verify(sensorDataRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
        List<SensorReading> stored = captor.getAllValues();

        assertThat(stored)
                .extracting(SensorReading::path)
                .contains(
                        "environment.wind.speedTrue",
                        "environment.wind.angleTrueWater",
                        "environment.wind.directionTrue");
        assertThat(stored).allSatisfy(r -> assertThat(r.tripId()).isEqualTo(tripId));
    }

    /**
     * Minimal in-memory StateStore double mirroring InMemoryStateStore's semantics
     * (signalk-adapter-mqtt), needed here because domain tests can't depend on adapters.
     */
    private static class FakeStateStore implements StateStore {
        private record Entry(Object value, Instant timestamp) {}

        private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();

        private String key(BoatId boatId, String key) {
            return boatId.value() + ":" + key;
        }

        @Override
        public <T> void put(BoatId boatId, String key, T value, Instant timestamp) {
            store.put(key(boatId, key), new Entry(value, timestamp));
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> Optional<TimestampedValue<T>> get(BoatId boatId, String key, Class<T> type) {
            Entry entry = store.get(key(boatId, key));
            if (entry == null) {
                return Optional.empty();
            }
            return Optional.of(new TimestampedValue<>((T) entry.value(), entry.timestamp()));
        }

        @Override
        public <T> Optional<T> getIfFresherThan(BoatId boatId, String key, Class<T> type, Duration maxAge) {
            return get(boatId, key, type)
                    .filter(tv -> Duration.between(tv.timestamp(), Instant.now()).compareTo(maxAge) <= 0)
                    .map(TimestampedValue::value);
        }
    }
}
