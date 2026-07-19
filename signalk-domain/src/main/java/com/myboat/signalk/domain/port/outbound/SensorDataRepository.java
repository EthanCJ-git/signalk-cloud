package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface SensorDataRepository {
    CompletableFuture<Void> save(SensorReading reading);
    CompletableFuture<Void> saveBatch(List<SensorReading> readings);
    CompletableFuture<List<SensorReading>> findByPath(BoatId boatId, String path, Instant from, Instant to);
    CompletableFuture<Void> flush();
}
