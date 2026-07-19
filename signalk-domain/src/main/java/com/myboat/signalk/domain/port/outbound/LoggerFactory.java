package com.myboat.signalk.domain.port.outbound;

/**
 * Factory for creating loggers.
 * Implementations are provided by the infrastructure layer.
 */
public interface LoggerFactory {

    Logger getLogger(Class<?> clazz);

    Logger getLogger(String name);
}
