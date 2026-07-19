package com.myboat.signalk.domain.service;

import com.myboat.signalk.domain.model.sensor.ApparentWind;
import com.myboat.signalk.domain.model.sensor.TrueWind;

import java.time.Instant;

public class TrueWindCalculator {

    public TrueWind calculate(
            ApparentWind apparentWind,
            double boatSpeedMetersPerSecond,
            double headingTrue,
            Instant timestamp) {

        double awa = apparentWind.angleRadians();
        double aws = apparentWind.speedMetersPerSecond();
        double bsp = boatSpeedMetersPerSecond;

        double twsX = aws * Math.cos(awa) - bsp;
        double twsY = aws * Math.sin(awa);
        double tws = Math.sqrt(twsX * twsX + twsY * twsY);

        double twa = Math.atan2(twsY, twsX);
        double twd = (headingTrue + twa + 2 * Math.PI) % (2 * Math.PI);

        return new TrueWind(tws, twa, twd, timestamp);
    }
}
