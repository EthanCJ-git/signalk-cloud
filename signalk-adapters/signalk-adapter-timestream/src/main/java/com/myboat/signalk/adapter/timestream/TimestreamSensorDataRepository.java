package com.myboat.signalk.adapter.timestream;

import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.sensor.SensorReading;
import com.myboat.signalk.domain.port.outbound.SensorDataRepository;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.timestreamquery.TimestreamQueryClient;
import software.amazon.awssdk.services.timestreamquery.model.QueryRequest;
import software.amazon.awssdk.services.timestreamquery.model.QueryResponse;
import software.amazon.awssdk.services.timestreamwrite.TimestreamWriteClient;
import software.amazon.awssdk.services.timestreamwrite.model.*;
import software.amazon.awssdk.services.timestreamwrite.model.Record;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

@Repository
public class TimestreamSensorDataRepository implements SensorDataRepository {

    private static final Logger log = LoggerFactory.getLogger(TimestreamSensorDataRepository.class);
    private static final int MAX_BUFFER_SIZE = 100;

    private final TimestreamWriteClient writeClient;
    private final TimestreamQueryClient queryClient;
    private final TimestreamConfig config;

    private final List<Record> buffer = new ArrayList<>();
    private final ReentrantLock bufferLock = new ReentrantLock();

    public TimestreamSensorDataRepository(
            TimestreamWriteClient writeClient,
            TimestreamQueryClient queryClient,
            TimestreamConfig config) {
        this.writeClient = writeClient;
        this.queryClient = queryClient;
        this.config = config;
    }

    @Override
    public CompletableFuture<Void> save(SensorReading reading) {
        return CompletableFuture.runAsync(() -> {
            Record record = toTimestreamRecord(reading);
            bufferLock.lock();
            try {
                buffer.add(record);
                if (buffer.size() >= MAX_BUFFER_SIZE) {
                    flushBufferInternal();
                }
            } finally {
                bufferLock.unlock();
            }
        });
    }

    @Override
    public CompletableFuture<Void> saveBatch(List<SensorReading> readings) {
        return CompletableFuture.runAsync(() -> {
            List<Record> records = readings.stream()
                    .map(this::toTimestreamRecord)
                    .toList();

            bufferLock.lock();
            try {
                buffer.addAll(records);
                if (buffer.size() >= MAX_BUFFER_SIZE) {
                    flushBufferInternal();
                }
            } finally {
                bufferLock.unlock();
            }
        });
    }

    @Override
    public CompletableFuture<List<SensorReading>> findByPath(
            BoatId boatId,
            String path,
            Instant from,
            Instant to) {

        return CompletableFuture.supplyAsync(() -> {
            String query = String.format("""
                SELECT time, boat_id, path, measure_value::double as value, source
                FROM "%s"."%s"
                WHERE boat_id = '%s'
                  AND path = '%s'
                  AND time BETWEEN from_iso8601_timestamp('%s')
                              AND from_iso8601_timestamp('%s')
                ORDER BY time ASC
                """,
                    config.getDatabase(),
                    config.getTable(),
                    boatId.value(),
                    path,
                    from.toString(),
                    to.toString());

            QueryRequest request = QueryRequest.builder()
                    .queryString(query)
                    .build();

            QueryResponse response = queryClient.query(request);

            return response.rows().stream()
                    .map(row -> new SensorReading(
                            BoatId.of(row.data().get(1).scalarValue()),
                            row.data().get(2).scalarValue(),
                            Instant.parse(row.data().get(0).scalarValue()),
                            Double.parseDouble(row.data().get(3).scalarValue()),
                            nullIfEmpty(row.data().get(4).scalarValue())))
                    .toList();
        });
    }

    @Override
    @Scheduled(fixedRate = 5000)
    public CompletableFuture<Void> flush() {
        return CompletableFuture.runAsync(() -> {
            bufferLock.lock();
            try {
                flushBufferInternal();
            } finally {
                bufferLock.unlock();
            }
        });
    }

    @PreDestroy
    public void onShutdown() {
        flush().join();
    }

    private void flushBufferInternal() {
        if (buffer.isEmpty()) {
            return;
        }

        WriteRecordsRequest request = WriteRecordsRequest.builder()
                .databaseName(config.getDatabase())
                .tableName(config.getTable())
                .records(new ArrayList<>(buffer))
                .build();

        try {
            writeClient.writeRecords(request);
            log.debug("Flushed {} records to TimeStream", buffer.size());
        } catch (RejectedRecordsException e) {
            e.rejectedRecords().forEach(rejected ->
                    log.warn("Record rejected: {}", rejected.reason()));
        }

        buffer.clear();
    }

    private Record toTimestreamRecord(SensorReading reading) {
        List<Dimension> dimensions = new ArrayList<>(List.of(
                Dimension.builder().name("boat_id").value(reading.boatId().value()).build(),
                Dimension.builder().name("path").value(reading.path()).build(),
                Dimension.builder().name("source").value(
                        reading.source() != null ? reading.source() : "unknown").build()
        ));
        if (reading.tripId() != null) {
            dimensions.add(Dimension.builder().name("trip_id").value(reading.tripId().value()).build());
        }

        return Record.builder()
                .dimensions(dimensions)
                .measureName("value")
                .measureValue(String.valueOf(reading.value()))
                .measureValueType(MeasureValueType.DOUBLE)
                .time(String.valueOf(reading.timestamp().toEpochMilli()))
                .timeUnit(TimeUnit.MILLISECONDS)
                .build();
    }

    private String nullIfEmpty(String value) {
        return "null".equals(value) ? null : value;
    }
}
