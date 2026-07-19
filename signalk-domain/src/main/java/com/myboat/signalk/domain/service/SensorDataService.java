package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.ApparentWind;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.sensor.TrueWind;
import com.myboat.signalk.domain.port.outbound.*;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SensorDataService {

    private static final Duration MAX_DATA_AGE = Duration.ofSeconds(5);

    private static final Map<String, StoragePolicy> STORAGE_POLICIES = Map.of(
            "navigation.position", StoragePolicy.timeOnly(Duration.ofSeconds(10)),
            "navigation.speedOverGround", StoragePolicy.timeOnly(Duration.ofSeconds(5)),
            "navigation.headingTrue", StoragePolicy.timeOnly(Duration.ofSeconds(5)),
            "electrical.batteries.house.voltage", StoragePolicy.withChangeThreshold(Duration.ofMinutes(1), 0.1),
            "environment.depth.belowTransducer", StoragePolicy.withChangeThreshold(Duration.ofSeconds(30), 0.5)
    );

    private static final StoragePolicy DEFAULT_POLICY = StoragePolicy.timeOnly(Duration.ofMinutes(5));

    private final Logger log;
    private final SensorDataRepository sensorDataRepository;
    private final RealtimePublisher realtimePublisher;
    private final StateStore stateStore;
    private final TrueWindCalculator trueWindCalculator;

    public SensorDataService(
            LoggerFactory loggerFactory,
            SensorDataRepository sensorDataRepository,
            RealtimePublisher realtimePublisher,
            StateStore stateStore,
            TrueWindCalculator trueWindCalculator) {
        this.log = loggerFactory.getLogger(SensorDataService.class);
        this.sensorDataRepository = sensorDataRepository;
        this.realtimePublisher = realtimePublisher;
        this.stateStore = stateStore;
        this.trueWindCalculator = trueWindCalculator;
    }

    public void processReading(SensorReading reading) {
        log.trace("Processing reading: {} = {} for boat {}",
                reading.path(), reading.value(), reading.boatId());

        realtimePublisher.publishReading(reading);
        routeToCalculations(reading);

        if (shouldStore(reading)) {
            log.trace("Storing reading for path {}", reading.path());
            sensorDataRepository.save(reading);
        }
    }

    public List<SensorReading> getHistoricalData(BoatId boatId, String path, Instant from, Instant to) {
        log.debug("Fetching historical data for boat {}, path {}, from {} to {}",
                boatId, path, from, to);
        return sensorDataRepository.findByPath(boatId, path, from, to).join();
    }

    private void routeToCalculations(SensorReading reading) {
        switch (reading.path()) {
            case "navigation.speedThroughWater" -> {
                stateStore.put(reading.boatId(), "boatSpeed", reading.value(), reading.timestamp());
                tryCalculateTrueWind(reading.boatId(), reading.timestamp());
            }
            case "navigation.headingTrue" -> {
                stateStore.put(reading.boatId(), "headingTrue", reading.value(), reading.timestamp());
                tryCalculateTrueWind(reading.boatId(), reading.timestamp());
            }
            case "environment.wind.speedApparent" -> {
                stateStore.put(reading.boatId(), "apparentWindSpeed", reading.value(), reading.timestamp());
                tryBuildApparentWind(reading.boatId(), reading.timestamp());
            }
            case "environment.wind.angleApparent" -> {
                stateStore.put(reading.boatId(), "apparentWindAngle", reading.value(), reading.timestamp());
                tryBuildApparentWind(reading.boatId(), reading.timestamp());
            }
        }
    }

    private void tryBuildApparentWind(BoatId boatId, Instant timestamp) {
        Optional<Double> speed = stateStore.getIfFresherThan(
                boatId, "apparentWindSpeed", Double.class, MAX_DATA_AGE);
        Optional<Double> angle = stateStore.getIfFresherThan(
                boatId, "apparentWindAngle", Double.class, MAX_DATA_AGE);

        if (speed.isPresent() && angle.isPresent()) {
            ApparentWind apparentWind = new ApparentWind(speed.get(), angle.get(), timestamp);
            stateStore.put(boatId, "apparentWind", apparentWind, timestamp);
            tryCalculateTrueWind(boatId, timestamp);
        }
    }

    private void tryCalculateTrueWind(BoatId boatId, Instant timestamp) {
        Optional<ApparentWind> apparentWind = stateStore.getIfFresherThan(
                boatId, "apparentWind", ApparentWind.class, MAX_DATA_AGE);
        Optional<Double> boatSpeed = stateStore.getIfFresherThan(
                boatId, "boatSpeed", Double.class, MAX_DATA_AGE);
        Optional<Double> heading = stateStore.getIfFresherThan(
                boatId, "headingTrue", Double.class, MAX_DATA_AGE);

        if (apparentWind.isPresent() && boatSpeed.isPresent() && heading.isPresent()) {
            TrueWind trueWind = trueWindCalculator.calculate(
                    apparentWind.get(), boatSpeed.get(), heading.get(), timestamp);
            log.debug("Calculated true wind for boat {}: TWS={}, TWA={}",
                    boatId, trueWind.speedMetersPerSecond(), trueWind.angleRadians());
            realtimePublisher.publishTrueWind(boatId, trueWind);
        }
    }

    private boolean shouldStore(SensorReading reading) {
        StoragePolicy policy = STORAGE_POLICIES.getOrDefault(reading.path(), DEFAULT_POLICY);
        String lastStoredKey = "lastStored:" + reading.path();

        Optional<StateStore.TimestampedValue<StoredRecord>> lastStored = stateStore.get(
                reading.boatId(), lastStoredKey, StoredRecord.class);

        if (lastStored.isEmpty()) {
            markAsStored(reading, lastStoredKey);
            return true;
        }

        StateStore.TimestampedValue<StoredRecord> stored = lastStored.get();
        Duration elapsed = Duration.between(stored.timestamp(), reading.timestamp());

        if (elapsed.compareTo(policy.minInterval()) >= 0) {
            markAsStored(reading, lastStoredKey);
            return true;
        }

        if (policy.changeThreshold() != null) {
            double delta = Math.abs(reading.value() - stored.value().value());
            if (delta >= policy.changeThreshold()) {
                markAsStored(reading, lastStoredKey);
                return true;
            }
        }

        return false;
    }

    private void markAsStored(SensorReading reading, String key) {
        stateStore.put(reading.boatId(), key, new StoredRecord(reading.value()), reading.timestamp());
    }

    private record StoredRecord(double value) {}
}
