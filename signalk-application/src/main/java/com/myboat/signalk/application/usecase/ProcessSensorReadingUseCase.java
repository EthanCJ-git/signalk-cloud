package com.myboat.signalk.application.usecase;

import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.service.SensorDataService;
import jakarta.inject.Inject;
import jakarta.inject.Named;

@Named
public class ProcessSensorReadingUseCase {

    private final SensorDataService sensorDataService;

    @Inject
    public ProcessSensorReadingUseCase(SensorDataService sensorDataService) {
        this.sensorDataService = sensorDataService;
    }

    public void execute(SensorReading reading) {
        sensorDataService.processReading(reading);
    }
}
