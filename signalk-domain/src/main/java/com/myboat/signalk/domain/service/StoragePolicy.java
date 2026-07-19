package com.myboat.signalk.domain.service;

import java.time.Duration;

public record StoragePolicy(
        Duration minInterval,
        Double changeThreshold
) {
    public static StoragePolicy timeOnly(Duration interval) {
        return new StoragePolicy(interval, null);
    }

    public static StoragePolicy withChangeThreshold(Duration interval, double threshold) {
        return new StoragePolicy(interval, threshold);
    }
}
