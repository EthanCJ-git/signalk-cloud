package com.myboat.signalk.adapter.dynamodb;

import com.myboat.signalk.domain.model.boat.Boat;
import com.myboat.signalk.domain.model.boat.BoatId;
import com.myboat.signalk.domain.model.boat.ProvisioningStatus;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.port.outbound.BoatRepository;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class DynamoDbBoatRepository implements BoatRepository {

    private final DynamoDbTable<BoatRecord> table;
    private final DynamoDbIndex<BoatRecord> tenantIndex;
    private final DynamoDbIndex<BoatRecord> thingNameIndex;

    public DynamoDbBoatRepository(DynamoDbEnhancedClient dynamoDbEnhanced) {
        this.table = dynamoDbEnhanced.table("Boats", TableSchema.fromBean(BoatRecord.class));
        this.tenantIndex = table.index("TenantIndex");
        this.thingNameIndex = table.index("ThingNameIndex");
    }

    @Override
    public void save(Boat boat) {
        table.putItem(toRecord(boat));
    }

    @Override
    public Optional<Boat> findById(BoatId id) {
        BoatRecord record = table.getItem(Key.builder().partitionValue(id.value()).build());
        return Optional.ofNullable(record).map(this::toDomain);
    }

    @Override
    public Optional<Boat> findByIotThingName(String thingName) {
        return thingNameIndex.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(thingName).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .findFirst()
                .map(this::toDomain);
    }

    @Override
    public List<Boat> findByTenantId(TenantId tenantId) {
        return tenantIndex.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(tenantId.value()).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .map(this::toDomain)
                .toList();
    }

    @Override
    public int countByTenantId(TenantId tenantId) {
        return findByTenantId(tenantId).size();
    }

    @Override
    public void delete(BoatId id) {
        table.deleteItem(Key.builder().partitionValue(id.value()).build());
    }

    private BoatRecord toRecord(Boat boat) {
        BoatRecord record = new BoatRecord();
        record.setBoatId(boat.id().value());
        record.setTenantId(boat.tenantId().value());
        record.setName(boat.name());
        record.setSerialNumber(boat.serialNumber());
        record.setProvisioningStatus(boat.provisioningStatus().name());
        record.setIotThingName(boat.iotThingName());
        record.setIotCertificateArn(boat.iotCertificateArn());
        record.setCreatedAt(boat.createdAt().toString());
        if (boat.lastConnectedAt() != null) {
            record.setLastConnectedAt(boat.lastConnectedAt().toString());
        }
        return record;
    }

    private Boat toDomain(BoatRecord record) {
        return new Boat(
                BoatId.of(record.getBoatId()),
                TenantId.of(record.getTenantId()),
                record.getName(),
                record.getSerialNumber(),
                ProvisioningStatus.valueOf(record.getProvisioningStatus()),
                record.getIotThingName(),
                record.getIotCertificateArn(),
                Instant.parse(record.getCreatedAt()),
                record.getLastConnectedAt() != null ? Instant.parse(record.getLastConnectedAt()) : null
        );
    }
}
