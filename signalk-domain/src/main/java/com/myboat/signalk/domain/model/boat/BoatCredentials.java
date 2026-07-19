package com.myboat.signalk.domain.model.boat;

public record BoatCredentials(
        String certificatePem,
        String privateKeyPem,
        String rootCaPem,
        String iotEndpoint,
        String thingName
) {}
