# Architecture

This document describes the system architecture of SignalK Cloud.

## Table of Contents

1. [Overview](#overview)
2. [Hexagonal Architecture](#hexagonal-architecture)
3. [Module Structure](#module-structure)
4. [Data Flow](#data-flow)
5. [Multi-Tenancy](#multi-tenancy)
6. [Security](#security)
7. [Scalability](#scalability)

## Overview

SignalK Cloud is designed as a cloud-native, multi-tenant SaaS platform for boat monitoring. The system ingests real-time sensor data from boats, processes it, and serves it to users via REST APIs and WebSocket streams.

### High-Level Architecture

```
                                    ┌─────────────────────────────────────────┐
                                    │              AWS Cloud                   │
┌──────────────┐                    │                                         │
│              │   MQTT/TLS         │  ┌─────────────┐    ┌───────────────┐  │
│  Boat with   │───────────────────────▶│  IoT Core   │───▶│   Processor   │  │
│  SignalK     │   Per-boat certs   │  │  (MQTT)     │    │   (Fargate)   │  │
│              │                    │  └─────────────┘    └───────┬───────┘  │
└──────────────┘                    │                             │          │
                                    │         ┌───────────────────┼─────┐    │
                                    │         │                   │     │    │
                                    │         ▼                   ▼     ▼    │
┌──────────────┐                    │  ┌───────────┐  ┌───────────┐  ┌────┐ │
│   Browser    │   HTTPS            │  │ DynamoDB  │  │TimeStream │  │IoT │ │
│   (React)    │◀──────────────────────│ (Entities)│  │(Sensors)  │  │Core│ │
└──────────────┘                    │  └───────────┘  └───────────┘  └──┬─┘ │
       │                            │         ▲                         │    │
       │                            │         │                         │    │
       │      ┌─────────────────────│─────────┴─────────────────────────┘    │
       │      │                     │                                        │
       │      ▼                     │                                        │
       │  ┌───────────┐             │  ┌─────────────┐                       │
       └─▶│    ALB    │─────────────│─▶│  REST API   │                       │
          └───────────┘             │  │  (Fargate)  │                       │
                                    │  └─────────────┘                       │
       WebSocket                    │                                        │
       (live data)                  │  ┌─────────────┐                       │
       ◀────────────────────────────│──│  Cognito    │                       │
                                    │  │  (Auth)     │                       │
                                    │  └─────────────┘                       │
                                    │                                        │
                                    └────────────────────────────────────────┘
```

## Hexagonal Architecture

The application follows hexagonal architecture (ports and adapters) to maintain clean separation between business logic and infrastructure.

### Layer Responsibilities

```
┌─────────────────────────────────────────────────────────────────────────┐
│                           INFRASTRUCTURE                                 │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │                        signalk-bootstrap                            │ │
│  │  • Spring Boot application class                                    │ │
│  │  • @Configuration classes for bean wiring                          │ │
│  │  • Infrastructure implementations (Slf4jLogger)                     │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                                                          │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────┐       │
│  │ adapter-web │ │ adapter-mqtt│ │adapter-dyndb│ │ adapter-*   │       │
│  │             │ │             │ │             │ │             │       │
│  │ REST API    │ │ MQTT sub/pub│ │ DynamoDB    │ │ TimeStream, │       │
│  │ Controllers │ │ Handlers    │ │ Repos       │ │ IoT, Billing│       │
│  └──────┬──────┘ └──────┬──────┘ └──────┬──────┘ └──────┬──────┘       │
│         │               │               │               │               │
└─────────┼───────────────┼───────────────┼───────────────┼───────────────┘
          │               │               │               │
          │    Calls      │   Implements  │   Implements  │
          │    Use Cases  │   Ports       │   Ports       │
          │               │               │               │
          ▼               ▼               ▼               ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                           APPLICATION                                    │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │                     signalk-application                             │ │
│  │                                                                      │ │
│  │  RegisterBoatUseCase    GetBoatUseCase     ProcessSensorReadingUseCase
│  │  ListBoatsUseCase       RemoveBoatUseCase  GetHistoricalDataUseCase │ │
│  │  GetSubscriptionUseCase CreateCheckoutUseCase CancelSubscriptionUseCase
│  │                                                                      │ │
│  │  • Thin use cases with single execute() method                      │ │
│  │  • Delegates to domain services                                     │ │
│  │  • Uses @Named and @Inject (jakarta.inject)                         │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                    │                                     │
└────────────────────────────────────┼─────────────────────────────────────┘
                                     │ Calls Domain Services
                                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                              DOMAIN                                      │
│  ┌────────────────────────────────────────────────────────────────────┐ │
│  │                       signalk-domain                                │ │
│  │                                                                      │ │
│  │  MODELS              SERVICES              PORTS (Interfaces)       │ │
│  │  ───────             ────────              ──────────────────       │ │
│  │  Organization        OrganizationService   OrganizationRepository   │ │
│  │  OrganizationMember  BoatService           BoatRepository           │ │
│  │  Boat                SubscriptionService   SensorDataRepository     │ │
│  │  BoatCredentials     SensorDataService     RealtimePublisher        │ │
│  │  SensorReading       AuthorizationService  FleetProvisioner         │ │
│  │  TenantId/UserId/... TrueWindCalculator    BillingProvider          │ │
│  │  SubscriptionTier                          Logger/LoggerFactory     │ │
│  │  Feature                                                            │ │
│  │                                                                      │ │
│  │  • Pure Java - NO framework dependencies                            │ │
│  │  • All business logic lives here                                    │ │
│  │  • Defines port interfaces for external dependencies                │ │
│  └────────────────────────────────────────────────────────────────────┘ │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Dependency Rule

Dependencies point inward. The domain layer has no knowledge of adapters or Spring.

```
signalk-bootstrap ──▶ signalk-application ──▶ signalk-domain
        │                     │
        └──▶ signalk-adapters─┘
                    │
                    └──▶ signalk-domain (for port interfaces)
```

## Module Structure

### signalk-domain

Pure domain logic with no external dependencies.

```
signalk-domain/
└── src/main/java/com/myboat/signalk/domain/
    ├── model/
    │   ├── TenantId.java           # Value object
    │   ├── UserId.java             # Value object
    │   ├── BoatId.java             # Value object
    │   ├── Organization.java       # Aggregate root
    │   ├── OrganizationMember.java # Entity
    │   ├── Boat.java               # Aggregate root
    │   ├── BoatCredentials.java    # Record
    │   ├── SensorReading.java      # Record
    │   ├── SubscriptionTier.java   # Enum with business rules
    │   ├── SubscriptionStatus.java # Enum
    │   ├── ProvisioningStatus.java # Enum
    │   ├── MemberRole.java         # Enum
    │   └── Feature.java            # Enum
    ├── service/
    │   ├── OrganizationService.java
    │   ├── BoatService.java
    │   ├── SubscriptionService.java
    │   ├── SensorDataService.java
    │   ├── AuthorizationService.java
    │   └── TrueWindCalculator.java
    ├── port/
    │   └── outbound/
    │       ├── OrganizationRepository.java
    │       ├── OrganizationMemberRepository.java
    │       ├── BoatRepository.java
    │       ├── SensorDataRepository.java
    │       ├── RealtimePublisher.java
    │       ├── StateStore.java
    │       ├── FleetProvisioner.java
    │       ├── BillingProvider.java
    │       ├── Logger.java
    │       └── LoggerFactory.java
    └── exception/
        ├── DomainException.java
        ├── BoatNotFoundException.java
        ├── OrganizationNotFoundException.java
        ├── BoatLimitExceededException.java
        ├── UnauthorizedAccessException.java
        └── FeatureNotAvailableException.java
```

### signalk-application

Thin use case layer.

```
signalk-application/
└── src/main/java/com/myboat/signalk/application/usecase/
    ├── RegisterBoatUseCase.java
    ├── GetBoatUseCase.java
    ├── ListBoatsUseCase.java
    ├── RemoveBoatUseCase.java
    ├── GetSubscriptionUseCase.java
    ├── CreateCheckoutUseCase.java
    ├── CreateBillingPortalUseCase.java
    ├── CancelSubscriptionUseCase.java
    ├── ProcessSensorReadingUseCase.java
    └── GetHistoricalDataUseCase.java
```

### signalk-adapters

Infrastructure implementations.

```
signalk-adapters/
├── signalk-adapter-web/
│   └── src/main/java/com/myboat/signalk/adapter/web/
│       ├── BoatController.java
│       ├── SubscriptionController.java
│       ├── UserPrincipal.java
│       └── GlobalExceptionHandler.java
├── signalk-adapter-mqtt/
│   └── src/main/java/com/myboat/signalk/adapter/mqtt/
│       ├── IoTCoreMqttAdapter.java
│       ├── IoTCoreRealtimePublisher.java
│       ├── InMemoryStateStore.java
│       └── MqttConfig.java
├── signalk-adapter-dynamodb/
│   └── src/main/java/com/myboat/signalk/adapter/dynamodb/
│       ├── DynamoDbOrganizationRepository.java
│       ├── DynamoDbBoatRepository.java
│       ├── OrganizationRecord.java
│       ├── BoatRecord.java
│       └── DynamoDbConfig.java
├── signalk-adapter-timestream/
│   └── src/main/java/com/myboat/signalk/adapter/timestream/
│       ├── TimestreamSensorDataRepository.java
│       └── TimestreamConfig.java
├── signalk-adapter-iot/
│   └── src/main/java/com/myboat/signalk/adapter/iot/
│       ├── AwsFleetProvisioner.java
│       └── IotConfig.java
└── signalk-adapter-billing/
    └── src/main/java/com/myboat/signalk/adapter/billing/
        └── MockBillingProvider.java
```

### signalk-bootstrap

Spring Boot assembly.

```
signalk-bootstrap/
└── src/main/
    ├── java/com/myboat/signalk/
    │   ├── SignalkCloudApplication.java
    │   ├── config/
    │   │   ├── DomainServiceConfig.java
    │   │   └── AwsProperties.java
    │   └── infrastructure/
    │       └── logging/
    │           ├── Slf4jLogger.java
    │           └── Slf4jLoggerFactory.java
    └── resources/
        ├── application.yml
        ├── application-local.yml
        ├── application-dev.yml
        └── application-prod.yml
```

## Data Flow

### Sensor Data Ingestion

```
1. Boat publishes SignalK delta to IoT Core
   Topic: boats/{thingName}/raw/{path}
   Payload: {"path":"...", "value":..., "timestamp":"...", "source":"..."}

2. IoTCoreMqttAdapter receives message
   - Subscribes to: boats/+/raw/#
   - Deserializes SignalKDelta
   - Maps to SensorReading

3. ProcessSensorReadingUseCase.execute(reading)
   - Delegates to SensorDataService

4. SensorDataService processes reading
   - Applies filtering policy (rate limiting by path)
   - Checks state store for last value/timestamp
   - If derived data needed, calls TrueWindCalculator
   - Publishes to RealtimePublisher for live clients
   - Saves to SensorDataRepository

5. TimestreamSensorDataRepository buffers and flushes
   - Buffers up to 100 records
   - Flushes every 5 seconds or when buffer full
   - Writes to TimeStream as time-series data

6. IoTCoreRealtimePublisher publishes processed data
   Topic: boats/{boatId}/live/{path}
   - Frontend WebSocket clients subscribe here
```

### Sensor Filtering Policies

```java
// Defined in SensorDataService
private static final Map<String, FilterPolicy> FILTER_POLICIES = Map.of(
    "navigation.position", new RateFilter(Duration.ofSeconds(10)),
    "navigation.speedOverGround", new RateFilter(Duration.ofSeconds(5)),
    "navigation.headingTrue", new RateFilter(Duration.ofSeconds(5)),
    "electrical.batteries.house.voltage", new HybridFilter(
        Duration.ofMinutes(1), 0.1  // every 1min OR if changed >0.1V
    ),
    "environment.depth.belowTransducer", new HybridFilter(
        Duration.ofSeconds(30), 0.5  // every 30s OR if changed >0.5m
    )
);
// Default: every 5 minutes
```

### Boat Registration

```
1. User calls POST /api/boats
   - Request: {name, serialNumber}
   - Auth: JWT with userId, tenantId

2. BoatController calls RegisterBoatUseCase

3. RegisterBoatUseCase delegates to BoatService

4. BoatService.registerBoat():
   a. Validates organization can add boat (tier limits)
   b. Creates Boat entity with PENDING status
   c. Saves to BoatRepository
   d. Calls FleetProvisioner.provisionBoat()
   e. Updates boat with IoT details, status = ACTIVE
   f. Returns Boat + BoatCredentials

5. AwsFleetProvisioner.provisionBoat():
   a. CreateThing (IoT Core)
   b. CreateKeysAndCertificate
   c. AttachPolicy (boat policy)
   d. AttachThingPrincipal
   e. Returns certs + endpoint

6. Response includes certificates for boat setup
```

## Multi-Tenancy

### Tenant Isolation

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Organization (Tenant)                         │
│  TenantId: org_abc123                                               │
│                                                                      │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐              │
│  │    Owner     │  │    Admin     │  │   Member     │              │
│  │  user_001    │  │  user_002    │  │  user_003    │              │
│  └──────────────┘  └──────────────┘  └──────────────┘              │
│                                                                      │
│  ┌────────────────────────────────────────────────────────────────┐ │
│  │                           Boats                                 │ │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐         │ │
│  │  │  Boat A      │  │  Boat B      │  │  Boat C      │         │ │
│  │  │  boat_111    │  │  boat_222    │  │  boat_333    │         │ │
│  │  └──────────────┘  └──────────────┘  └──────────────┘         │ │
│  └────────────────────────────────────────────────────────────────┘ │
│                                                                      │
│  Subscription: PRO ($24.99/mo)                                      │
│  Limits: 10 boats, 10 users, 90 days retention                      │
└─────────────────────────────────────────────────────────────────────┘
```

### Data Partitioning

**DynamoDB:**
- Organizations table: PK = tenantId
- Boats table: PK = boatId, GSI on tenantId
- OrganizationMembers table: PK = tenantId + userId, GSI on userId

**TimeStream:**
- All sensor data in single table
- Dimension: boat_id (used for queries)
- Authorization checked at application level before query

**IoT Core:**
- Each boat has unique Thing with unique certificate
- Policy restricts boat to its own topics: `boats/{thingName}/*`

## Security

### Authentication Flow

```
┌──────────┐         ┌─────────────┐         ┌─────────────┐
│  Client  │         │   Cognito   │         │  REST API   │
└────┬─────┘         └──────┬──────┘         └──────┬──────┘
     │                      │                       │
     │  1. Login            │                       │
     │─────────────────────▶│                       │
     │                      │                       │
     │  2. JWT tokens       │                       │
     │◀─────────────────────│                       │
     │                      │                       │
     │  3. API request + JWT                        │
     │─────────────────────────────────────────────▶│
     │                      │                       │
     │                      │  4. Validate JWT      │
     │                      │◀──────────────────────│
     │                      │                       │
     │                      │  5. Claims            │
     │                      │──────────────────────▶│
     │                      │                       │
     │  6. Response                                 │
     │◀─────────────────────────────────────────────│
```

### IoT Core Authentication

```
┌──────────┐         ┌─────────────┐
│   Boat   │         │  IoT Core   │
└────┬─────┘         └──────┬──────┘
     │                      │
     │  TLS + Client Cert   │
     │─────────────────────▶│
     │                      │
     │  Verify cert chain   │
     │  Check policy        │
     │                      │
     │  Connection OK       │
     │◀─────────────────────│
     │                      │
     │  PUBLISH boats/{thingName}/raw/...
     │─────────────────────▶│
     │                      │
     │  Policy allows ✓     │
```

### Authorization Matrix

| Action | Owner | Admin | Member | Viewer |
|--------|-------|-------|--------|--------|
| View boats | ✓ | ✓ | ✓ | ✓ |
| View live data | ✓ | ✓ | ✓ | ✓ |
| View historical data | ✓ | ✓ | ✓ | ✓ |
| Register boat | ✓ | ✓ | ✗ | ✗ |
| Remove boat | ✓ | ✓ | ✗ | ✗ |
| Manage members | ✓ | ✓ | ✗ | ✗ |
| Manage billing | ✓ | ✗ | ✗ | ✗ |
| Delete organization | ✓ | ✗ | ✗ | ✗ |

## Scalability

### Horizontal Scaling

```
                              ┌─────────────┐
                              │     ALB     │
                              └──────┬──────┘
                                     │
           ┌─────────────────────────┼─────────────────────────┐
           │                         │                         │
           ▼                         ▼                         ▼
    ┌─────────────┐           ┌─────────────┐           ┌─────────────┐
    │  Processor  │           │  Processor  │           │  Processor  │
    │  Task 1     │           │  Task 2     │           │  Task N     │
    └─────────────┘           └─────────────┘           └─────────────┘
           │                         │                         │
           └─────────────────────────┼─────────────────────────┘
                                     │
                                     ▼
                              ┌─────────────┐
                              │  IoT Core   │
                              │  (Managed)  │
                              └─────────────┘
```

### Service Limits

| Service | Limit | Mitigation |
|---------|-------|------------|
| IoT Core messages | 100K/sec per account | Sufficient for thousands of boats |
| TimeStream writes | 1000 records/batch | Batching in adapter |
| DynamoDB | On-demand (auto-scale) | PAY_PER_REQUEST mode |
| Fargate | Account limits | Request increase if needed |

### Performance Optimizations

1. **Sensor filtering** - Reduces write volume by 90%+
2. **TimeStream batching** - 100 records per write
3. **DynamoDB GSIs** - Efficient queries by tenant/user
4. **MQTT QoS 0** - Fire-and-forget for sensor data (acceptable loss)
5. **Connection pooling** - AWS SDK manages connections
