package com.myboat.signalk.adapter.dynamodb;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.trip.Trip;
import com.myboat.signalk.domain.model.trip.TripId;
import com.myboat.signalk.domain.model.trip.TripStatus;
import com.myboat.signalk.domain.port.outbound.TripRepository;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

import java.time.Instant;
import java.util.Optional;

@Repository
public class DynamoDbTripRepository implements TripRepository {

    private final DynamoDbTable<TripRecord> table;
    private final DynamoDbIndex<TripRecord> boatIndex;

    public DynamoDbTripRepository(DynamoDbEnhancedClient dynamoDbEnhanced) {
        this.table = dynamoDbEnhanced.table("Trips", TableSchema.fromBean(TripRecord.class));
        this.boatIndex = table.index("BoatIndex");
    }

    @Override
    public void save(Trip trip) {
        table.putItem(toRecord(trip));
    }

    @Override
    public Optional<Trip> findById(TripId id) {
        TripRecord record = table.getItem(Key.builder().partitionValue(id.value()).build());
        return Optional.ofNullable(record).map(this::toDomain);
    }

    @Override
    public Optional<Trip> findActiveByBoat(BoatId boatId) {
        return boatIndex.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(boatId.value()).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .filter(record -> TripStatus.ACTIVE.name().equals(record.getStatus()))
                .findFirst()
                .map(this::toDomain);
    }

    private TripRecord toRecord(Trip trip) {
        TripRecord record = new TripRecord();
        record.setTripId(trip.id().value());
        record.setBoatId(trip.boatId().value());
        record.setTenantId(trip.tenantId().value());
        record.setStatus(trip.status().name());
        record.setStartedAt(trip.startedAt().toString());
        if (trip.endedAt() != null) {
            record.setEndedAt(trip.endedAt().toString());
        }
        return record;
    }

    private Trip toDomain(TripRecord record) {
        return new Trip(
                TripId.of(record.getTripId()),
                BoatId.of(record.getBoatId()),
                TenantId.of(record.getTenantId()),
                TripStatus.valueOf(record.getStatus()),
                Instant.parse(record.getStartedAt()),
                record.getEndedAt() != null ? Instant.parse(record.getEndedAt()) : null
        );
    }
}
