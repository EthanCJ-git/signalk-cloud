package com.myboat.signalk.adapter.dynamodb;

import com.myboat.signalk.domain.model.tenant.MemberRole;
import com.myboat.signalk.domain.model.tenant.OrganizationMember;
import com.myboat.signalk.domain.model.tenant.TenantId;
import com.myboat.signalk.domain.model.tenant.UserId;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeDefinition;
import software.amazon.awssdk.services.dynamodb.model.BillingMode;
import software.amazon.awssdk.services.dynamodb.model.CreateTableRequest;
import software.amazon.awssdk.services.dynamodb.model.GlobalSecondaryIndex;
import software.amazon.awssdk.services.dynamodb.model.KeySchemaElement;
import software.amazon.awssdk.services.dynamodb.model.KeyType;
import software.amazon.awssdk.services.dynamodb.model.Projection;
import software.amazon.awssdk.services.dynamodb.model.ProjectionType;
import software.amazon.awssdk.services.dynamodb.model.ScalarAttributeType;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.DYNAMODB;

@Testcontainers
class DynamoDbOrganizationMemberRepositoryTest {

    @Container
    static final LocalStackContainer LOCALSTACK = new LocalStackContainer(
            DockerImageName.parse("localstack/localstack:3.4"))
            .withServices(DYNAMODB);

    private static DynamoDbOrganizationMemberRepository repository;

    private static final TenantId TENANT_A = TenantId.of("tenant-a");
    private static final TenantId TENANT_B = TenantId.of("tenant-b");
    private static final UserId USER_1 = UserId.of("user-1");
    private static final UserId USER_2 = UserId.of("user-2");

    @BeforeAll
    static void setUp() {
        DynamoDbClient client = DynamoDbClient.builder()
                .endpointOverride(LOCALSTACK.getEndpointOverride(DYNAMODB))
                .region(Region.of(LOCALSTACK.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(
                                LOCALSTACK.getAccessKey(), LOCALSTACK.getSecretKey())))
                .build();

        createMembersTable(client);

        DynamoDbEnhancedClient enhanced = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(client)
                .build();
        repository = new DynamoDbOrganizationMemberRepository(enhanced);
    }

    private static void createMembersTable(DynamoDbClient client) {
        client.createTable(CreateTableRequest.builder()
                .tableName("OrganizationMembers")
                .billingMode(BillingMode.PAY_PER_REQUEST)
                .attributeDefinitions(
                        AttributeDefinition.builder().attributeName("tenantId")
                                .attributeType(ScalarAttributeType.S).build(),
                        AttributeDefinition.builder().attributeName("userId")
                                .attributeType(ScalarAttributeType.S).build())
                .keySchema(
                        KeySchemaElement.builder().attributeName("tenantId")
                                .keyType(KeyType.HASH).build(),
                        KeySchemaElement.builder().attributeName("userId")
                                .keyType(KeyType.RANGE).build())
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder()
                        .indexName("UserIndex")
                        .keySchema(KeySchemaElement.builder().attributeName("userId")
                                .keyType(KeyType.HASH).build())
                        .projection(Projection.builder()
                                .projectionType(ProjectionType.ALL).build())
                        .build())
                .build());

        client.waiter().waitUntilTableExists(b -> b.tableName("OrganizationMembers"));
    }

    @Test
    void savesAndReadsBackByTenantAndUser() {
        OrganizationMember member = new OrganizationMember(
                TENANT_A, USER_1, "user1@example.com", MemberRole.OWNER);
        repository.save(member);

        Optional<OrganizationMember> found =
                repository.findByTenantIdAndUserId(TENANT_A, USER_1);

        assertThat(found).isPresent();
        assertThat(found.get().tenantId()).isEqualTo(TENANT_A);
        assertThat(found.get().userId()).isEqualTo(USER_1);
        assertThat(found.get().email()).isEqualTo("user1@example.com");
        assertThat(found.get().role()).isEqualTo(MemberRole.OWNER);
        assertThat(found.get().joinedAt()).isEqualTo(member.joinedAt());
    }

    @Test
    void findByTenantIdAndUserIdReturnsEmptyWhenAbsent() {
        assertThat(repository.findByTenantIdAndUserId(TENANT_A, UserId.of("nobody")))
                .isEmpty();
    }

    @Test
    void findsAllMembersOfATenantAndCountsThem() {
        repository.save(new OrganizationMember(TENANT_B, USER_1, "u1@b.com", MemberRole.ADMIN));
        repository.save(new OrganizationMember(TENANT_B, USER_2, "u2@b.com", MemberRole.MEMBER));

        List<OrganizationMember> members = repository.findByTenantId(TENANT_B);

        assertThat(members).hasSize(2)
                .extracting(m -> m.userId().value())
                .containsExactlyInAnyOrder("user-1", "user-2");
        assertThat(repository.countByTenantId(TENANT_B)).isEqualTo(2);
    }

    @Test
    void findsMembershipsAcrossTenantsByUserViaGsi() {
        repository.save(new OrganizationMember(
                TenantId.of("tenant-x"), USER_2, "u2@x.com", MemberRole.VIEWER));
        repository.save(new OrganizationMember(
                TenantId.of("tenant-y"), USER_2, "u2@y.com", MemberRole.VIEWER));

        List<OrganizationMember> memberships = repository.findByUserId(USER_2);

        assertThat(memberships)
                .extracting(m -> m.tenantId().value())
                .contains("tenant-x", "tenant-y");
    }

    @Test
    void deletesAMembership() {
        TenantId tenant = TenantId.of("tenant-del");
        repository.save(new OrganizationMember(tenant, USER_1, "u1@del.com", MemberRole.MEMBER));
        assertThat(repository.findByTenantIdAndUserId(tenant, USER_1)).isPresent();

        repository.delete(tenant, USER_1);

        assertThat(repository.findByTenantIdAndUserId(tenant, USER_1)).isEmpty();
    }
}
