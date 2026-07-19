package com.myboat.signalk.domain.model.sensor;

import java.time.Instant;

public record ApparentWind(
        double speedMetersPerSecond,
        double angleRadians,
        Instant timestamp
) {}
