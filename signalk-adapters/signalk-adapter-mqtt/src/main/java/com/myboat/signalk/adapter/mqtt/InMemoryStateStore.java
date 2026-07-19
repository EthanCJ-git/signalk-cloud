package com.myboat.signalk.adapter.mqtt;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.port.outbound.StateStore;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryStateStore implements StateStore {

    private record Entry(Object value, Instant timestamp) {}

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();

    private String key(BoatId boatId, String key) {
        return boatId.value() + ":" + key;
    }

    @Override
    public <T> void put(BoatId boatId, String key, T value, Instant timestamp) {
        store.put(key(boatId, key), new Entry(value, timestamp));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<TimestampedValue<T>> get(BoatId boatId, String key, Class<T> type) {
        Entry entry = store.get(key(boatId, key));
        if (entry == null) {
            return Optional.empty();
        }
        return Optional.of(new TimestampedValue<>((T) entry.value(), entry.timestamp()));
    }

    @Override
    public <T> Optional<T> getIfFresherThan(BoatId boatId, String key, Class<T> type, Duration maxAge) {
        return get(boatId, key, type)
                .filter(tv -> Duration.between(tv.timestamp(), Instant.now()).compareTo(maxAge) <= 0)
                .map(TimestampedValue::value);
    }
}
