package com.myboat.signalk.domain.model.sensor;

import java.time.Instant;

public record TrueWind(
        double speedMetersPerSecond,
        double angleRadians,
        double directionTrue,
        Instant timestamp
) {}
