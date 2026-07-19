package com.myboat.signalk.domain.model.sensor;

import java.time.Instant;

public record Position(
        double latitude,
        double longitude,
        Instant timestamp
) {}
