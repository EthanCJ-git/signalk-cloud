package com.myboat.signalk.adapter.dynamodb;

import com.myboat.signalk.domain.model.billing.SubscriptionStatus;
import com.myboat.signalk.domain.model.billing.SubscriptionTier;
import com.myboat.signalk.domain.model.tenant.Organization;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.OrganizationRepository;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Repository
public class DynamoDbOrganizationRepository implements OrganizationRepository {

    private final DynamoDbTable<OrganizationRecord> table;
    private final DynamoDbIndex<OrganizationRecord> billingCustomerIndex;

    public DynamoDbOrganizationRepository(DynamoDbEnhancedClient dynamoDbEnhanced) {
        this.table = dynamoDbEnhanced.table("Organizations",
                TableSchema.fromBean(OrganizationRecord.class));
        this.billingCustomerIndex = table.index("BillingCustomerIndex");
    }

    @Override
    public void save(Organization organization) {
        OrganizationRecord record = toRecord(organization);
        table.putItem(record);
    }

    @Override
    public Optional<Organization> findById(TenantId id) {
        OrganizationRecord record = table.getItem(Key.builder()
                .partitionValue(id.value())
                .build());
        return Optional.ofNullable(record).map(this::toDomain);
    }

    @Override
    public Optional<Organization> findByBillingCustomerId(String billingCustomerId) {
        return billingCustomerIndex.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(billingCustomerId).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .findFirst()
                .map(this::toDomain);
    }

    @Override
    public Optional<Organization> findByUserId(UserId userId) {
        // This would need a GSI or separate lookup via member table
        // Simplified implementation - in production use a GSI
        return Optional.empty();
    }

    @Override
    public void delete(TenantId id) {
        table.deleteItem(Key.builder().partitionValue(id.value()).build());
    }

    private OrganizationRecord toRecord(Organization org) {
        OrganizationRecord record = new OrganizationRecord();
        record.setTenantId(org.id().value());
        record.setName(org.name());
        record.setOwnerUserId(org.ownerUserId().value());
        record.setCreatedAt(org.createdAt().toString());
        record.setTier(org.tier().name());
        record.setStatus(org.status().name());
        record.setBillingCustomerId(org.billingCustomerId());
        record.setBillingSubscriptionId(org.billingSubscriptionId());
        if (org.currentPeriodStart() != null) {
            record.setCurrentPeriodStart(org.currentPeriodStart().toString());
        }
        if (org.currentPeriodEnd() != null) {
            record.setCurrentPeriodEnd(org.currentPeriodEnd().toString());
        }
        if (org.cancelAt() != null) {
            record.setCancelAt(org.cancelAt().toString());
        }
        return record;
    }

    private Organization toDomain(OrganizationRecord record) {
        return new Organization(
                TenantId.of(record.getTenantId()),
                record.getName(),
                UserId.of(record.getOwnerUserId()),
                Instant.parse(record.getCreatedAt()),
                SubscriptionTier.valueOf(record.getTier()),
                SubscriptionStatus.valueOf(record.getStatus()),
                record.getBillingCustomerId(),
                record.getBillingSubscriptionId(),
                record.getCurrentPeriodStart() != null ? Instant.parse(record.getCurrentPeriodStart()) : null,
                record.getCurrentPeriodEnd() != null ? Instant.parse(record.getCurrentPeriodEnd()) : null,
                record.getCancelAt() != null ? Instant.parse(record.getCancelAt()) : null
        );
    }
}
