package com.myboat.signalk.adapter.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.myboat.signalk.application.usecase.ProcessSensorReadingUseCase;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.model.sensor.SignalKDelta;
import com.myboat.signalk.domain.service.BoatService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.crt.mqtt.MqttClientConnection;
import software.amazon.awssdk.crt.mqtt.MqttMessage;
import software.amazon.awssdk.crt.mqtt.QualityOfService;

import java.nio.charset.StandardCharsets;

@Component
public class IoTCoreMqttAdapter {

    private static final Logger log = LoggerFactory.getLogger(IoTCoreMqttAdapter.class);

    private final MqttClientConnection mqttConnection;
    private final ObjectMapper objectMapper;
    private final ProcessSensorReadingUseCase processSensorReadingUseCase;
    private final BoatService boatService;

    public IoTCoreMqttAdapter(
            MqttClientConnection mqttConnection,
            ObjectMapper objectMapper,
            ProcessSensorReadingUseCase processSensorReadingUseCase,
            BoatService boatService) {
        this.mqttConnection = mqttConnection;
        this.objectMapper = objectMapper;
        this.processSensorReadingUseCase = processSensorReadingUseCase;
        this.boatService = boatService;
    }

    @PostConstruct
    public void subscribe() {
        mqttConnection.subscribe("boats/+/raw/#", QualityOfService.AT_LEAST_ONCE, (MqttMessage message) -> {
            String topic = message.getTopic();
            try {
                handleMessage(topic, message.getPayload());
            } catch (Exception e) {
                log.error("Error processing message from topic {}", topic, e);
            }
        });

        log.info("Subscribed to boats/+/raw/#");
    }

    @PreDestroy
    public void disconnect() {
        try {
            mqttConnection.disconnect().get();
        } catch (Exception e) {
            log.warn("Error disconnecting from MQTT", e);
        }
    }

    private void handleMessage(String topic, byte[] payload) throws Exception {
        String json = new String(payload, StandardCharsets.UTF_8);
        SignalKDelta delta = objectMapper.readValue(json, SignalKDelta.class);
        BoatId boatId = extractBoatId(topic);

        String thingName = extractThingName(topic);
        boatService.recordBoatConnection(thingName);

        SensorReading reading = delta.toSensorReading(boatId);
        processSensorReadingUseCase.execute(reading);
    }

    private BoatId extractBoatId(String topic) {
        String[] parts = topic.split("/");
        return parts.length > 1 ? BoatId.of(parts[1]) : BoatId.of("unknown");
    }

    private String extractThingName(String topic) {
        String[] parts = topic.split("/");
        return parts.length > 1 ? parts[1] : "unknown";
    }
}
