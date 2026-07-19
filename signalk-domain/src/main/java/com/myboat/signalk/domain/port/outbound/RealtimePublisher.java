package com.myboat.signalk.domain.port.outbound;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.sensor.TrueWind;

import java.util.concurrent.CompletableFuture;

public interface RealtimePublisher {
    CompletableFuture<Void> publishReading(SensorReading reading);
    CompletableFuture<Void> publishTrueWind(BoatId boatId, TrueWind trueWind);
    CompletableFuture<Void> publishDerivedValue(BoatId boatId, String path, Object value);
}
