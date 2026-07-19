package com.myboat.signalk.adapter.dynamodb;

import com.myboat.signalk.domain.model.tenant.MemberRole;
import com.myboat.signalk.domain.model.tenant.OrganizationMember;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import com.myboat.signalk.domain.port.outbound.OrganizationMemberRepository;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.*;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class DynamoDbOrganizationMemberRepository implements OrganizationMemberRepository {

    private final DynamoDbTable<OrganizationMemberRecord> table;
    private final DynamoDbIndex<OrganizationMemberRecord> userIndex;

    public DynamoDbOrganizationMemberRepository(DynamoDbEnhancedClient dynamoDbEnhanced) {
        this.table = dynamoDbEnhanced.table("OrganizationMembers",
                TableSchema.fromBean(OrganizationMemberRecord.class));
        this.userIndex = table.index("UserIndex");
    }

    @Override
    public void save(OrganizationMember member) {
        table.putItem(toRecord(member));
    }

    @Override
    public Optional<OrganizationMember> findByTenantIdAndUserId(TenantId tenantId, UserId userId) {
        OrganizationMemberRecord record = table.getItem(Key.builder()
                .partitionValue(tenantId.value())
                .sortValue(userId.value())
                .build());
        return Optional.ofNullable(record).map(this::toDomain);
    }

    @Override
    public List<OrganizationMember> findByTenantId(TenantId tenantId) {
        return table.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(tenantId.value()).build()))
                .stream()
                .flatMap(page -> page.items().stream())
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<OrganizationMember> findByUserId(UserId userId) {
        return userIndex.query(QueryConditional.keyEqualTo(
                        Key.builder().partitionValue(userId.value()).build()))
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
    public void delete(TenantId tenantId, UserId userId) {
        table.deleteItem(Key.builder()
                .partitionValue(tenantId.value())
                .sortValue(userId.value())
                .build());
    }

    private OrganizationMemberRecord toRecord(OrganizationMember member) {
        OrganizationMemberRecord record = new OrganizationMemberRecord();
        record.setTenantId(member.tenantId().value());
        record.setUserId(member.userId().value());
        record.setEmail(member.email());
        record.setRole(member.role().name());
        record.setJoinedAt(member.joinedAt().toString());
        return record;
    }

    private OrganizationMember toDomain(OrganizationMemberRecord record) {
        return new OrganizationMember(
                TenantId.of(record.getTenantId()),
                UserId.of(record.getUserId()),
                record.getEmail(),
                MemberRole.valueOf(record.getRole()),
                Instant.parse(record.getJoinedAt())
        );
    }
}
