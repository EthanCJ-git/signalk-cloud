package com.myboat.signalk.infrastructure.logging;

import com.myboat.signalk.domain.port.outbound.Logger;
import com.myboat.signalk.domain.port.outbound.LoggerFactory;

public class Slf4jLoggerFactory implements LoggerFactory {

    @Override
    public Logger getLogger(Class<?> clazz) {
        return new Slf4jLogger(org.slf4j.LoggerFactory.getLogger(clazz));
    }

    @Override
    public Logger getLogger(String name) {
        return new Slf4jLogger(org.slf4j.LoggerFactory.getLogger(name));
    }
}
