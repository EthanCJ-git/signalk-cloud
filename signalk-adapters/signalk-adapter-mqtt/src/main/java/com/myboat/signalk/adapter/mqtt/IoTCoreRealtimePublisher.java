package com.myboat.signalk.adapter.mqtt;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.sensor.TrueWind;
import com.myboat.signalk.domain.port.outbound.RealtimePublisher;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.crt.mqtt.MqttClientConnection;
import software.amazon.awssdk.crt.mqtt.MqttMessage;
import software.amazon.awssdk.crt.mqtt.QualityOfService;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Component
public class IoTCoreRealtimePublisher implements RealtimePublisher {

    private final MqttClientConnection mqttConnection;
    private final ObjectMapper objectMapper;

    public IoTCoreRealtimePublisher(MqttClientConnection mqttConnection, ObjectMapper objectMapper) {
        this.mqttConnection = mqttConnection;
        this.objectMapper = objectMapper;
    }

    @Override
    public CompletableFuture<Void> publishReading(SensorReading reading) {
        String topic = String.format("boats/%s/live/%s",
                reading.boatId().value(),
                reading.path().replace('.', '/'));

        return publish(topic, reading);
    }

    @Override
    public CompletableFuture<Void> publishTrueWind(BoatId boatId, TrueWind trueWind) {
        String topic = String.format("boats/%s/live/environment/wind/true", boatId.value());
        return publish(topic, trueWind);
    }

    @Override
    public CompletableFuture<Void> publishDerivedValue(BoatId boatId, String path, Object value) {
        String topic = String.format("boats/%s/live/derived/%s",
                boatId.value(),
                path.replace('.', '/'));

        return publish(topic, Map.of("value", value));
    }

    private CompletableFuture<Void> publish(String topic, Object payload) {
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(payload);
            MqttMessage message = new MqttMessage(topic, bytes, QualityOfService.AT_LEAST_ONCE, false);
            return mqttConnection
                    .publish(message)
                    .thenApply(id -> null);
        } catch (JsonProcessingException e) {
            return CompletableFuture.failedFuture(e);
        }
    }
}
