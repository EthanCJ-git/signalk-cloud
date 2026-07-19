# CLAUDE.md

This file provides guidance for Claude Code when working on this project.

## Project Overview

SignalK Cloud is a multi-tenant boat monitoring platform. It ingests SignalK sensor data from sailboats via AWS IoT Core MQTT, processes it, stores time-series data in TimeStream, and serves it via a REST API.

## Architecture Pattern

This project uses **Hexagonal Architecture** (Ports & Adapters) with strict layer separation:

```
┌─────────────────────────────────────────────────────────────┐
│                      signalk-bootstrap                       │
│              (Spring Boot wiring, @Configuration)            │
└─────────────────────────────────────────────────────────────┘
                              │
        ┌─────────────────────┼─────────────────────┐
        │                     │                     │
        ▼                     ▼                     ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│ adapter-web   │    │ adapter-mqtt  │    │ adapter-*     │
│ (REST API)    │    │ (IoT Core)    │    │ (DynamoDB,    │
│               │    │               │    │  TimeStream,  │
│               │    │               │    │  Billing...)  │
└───────┬───────┘    └───────┬───────┘    └───────┬───────┘
        │                    │                    │
        └────────────────────┼────────────────────┘
                             │
                             ▼
              ┌─────────────────────────────┐
              │     signalk-application      │
              │   (Use cases - thin layer)   │
              │   Uses: @Named, @Inject      │
              └──────────────┬──────────────┘
                             │
                             ▼
              ┌─────────────────────────────┐
              │       signalk-domain         │
              │  (Domain services + models)  │
              │  NO framework dependencies   │
              └─────────────────────────────┘
```

## Critical Architecture Rules

### Domain Layer (`signalk-domain`)

- **NO Spring annotations** - no `@Service`, `@Component`, `@Autowired`
- **NO framework dependencies** - only pure Java
- Contains: domain models, domain services, port interfaces, domain exceptions
- Domain services have plain constructors accepting port interfaces
- Domain services contain ALL business logic and orchestration
- Port interfaces (in `domain.port.outbound`) define what the domain needs from the outside world

### Application Layer (`signalk-application`)

- **Thin use cases only** - one class per user action
- Uses `@Named` and `@Inject` from `jakarta.inject` (not Spring)
- Each use case has a single `execute()` method
- Use cases delegate to domain services - NO business logic here
- Use cases define their own Input/Output record types as needed

### Adapters (`signalk-adapters/*`)

- Implement port interfaces from domain
- **Call use cases, NOT domain services directly** (except for inbound adapters that ARE the entry point)
- May use Spring annotations (`@Component`, `@Repository`)
- May use SLF4J directly for logging

### Bootstrap (`signalk-bootstrap`)

- Spring Boot application assembly
- `@Configuration` classes that wire everything together
- Domain services instantiated via `@Bean` methods (manual construction)
- Contains SLF4J implementation of the domain's Logger port

## Module Dependencies

```
signalk-bootstrap
├── signalk-application
├── signalk-adapter-web
├── signalk-adapter-mqtt
├── signalk-adapter-timestream
├── signalk-adapter-dynamodb
├── signalk-adapter-iot
└── signalk-adapter-billing

signalk-application
└── signalk-domain

signalk-adapter-*
├── signalk-application (for calling use cases)
└── signalk-domain (for implementing ports)
```

## Key Packages

```
com.myboat.signalk.domain.model.*           # Value objects, entities, enums
com.myboat.signalk.domain.service.*         # Domain services (business logic)
com.myboat.signalk.domain.port.outbound.*   # Port interfaces (repositories, external services)
com.myboat.signalk.domain.exception.*       # Domain exceptions

com.myboat.signalk.application.usecase.*    # Use case classes

com.myboat.signalk.adapter.web.*            # REST controllers
com.myboat.signalk.adapter.mqtt.*           # MQTT handlers
com.myboat.signalk.adapter.dynamodb.*       # DynamoDB repositories
com.myboat.signalk.adapter.timestream.*     # TimeStream repositories
com.myboat.signalk.adapter.iot.*            # IoT provisioning
com.myboat.signalk.adapter.billing.*        # Billing integration

com.myboat.signalk.config.*                 # Spring configuration (in bootstrap)
com.myboat.signalk.infrastructure.*         # Infrastructure implementations (in bootstrap)
```

## Domain Models

All in `signalk-domain/src/main/java/com/myboat/signalk/domain/model/`:

| Model | Type | Description |
|-------|------|-------------|
| `TenantId` | Value Object | Organization identifier, has `.of(String)` and `.generate()` |
| `UserId` | Value Object | User identifier |
| `BoatId` | Value Object | Boat identifier |
| `Organization` | Entity | Tenant with tier, status, members, billing info |
| `OrganizationMember` | Entity | User membership in an organization |
| `Boat` | Entity | Registered boat with provisioning status |
| `BoatCredentials` | Record | IoT certificates for a boat |
| `SensorReading` | Record | Single sensor data point |
| `SubscriptionTier` | Enum | FREE, BASIC, PRO, UNLIMITED with limits |
| `SubscriptionStatus` | Enum | ACTIVE, TRIALING, PAST_DUE, CANCELED, etc. |
| `Feature` | Enum | LIVE_DATA, HISTORICAL_CHARTS, POLAR_GENERATION, ALERTS |

## Domain Services

All in `signalk-domain/src/main/java/com/myboat/signalk/domain/service/`:

| Service | Responsibility |
|---------|----------------|
| `OrganizationService` | Org creation, member management, tier enforcement |
| `BoatService` | Boat registration, provisioning orchestration |
| `SubscriptionService` | Billing integration, tier changes |
| `SensorDataService` | Sensor processing, filtering, derived calculations |
| `AuthorizationService` | Access control, feature gating |
| `TrueWindCalculator` | Pure math: TWS/TWA from apparent wind + boat motion |

## Port Interfaces

All in `signalk-domain/src/main/java/com/myboat/signalk/domain/port/outbound/`:

| Port | Description |
|------|-------------|
| `OrganizationRepository` | CRUD for organizations |
| `OrganizationMemberRepository` | CRUD for org memberships |
| `BoatRepository` | CRUD for boats |
| `SensorDataRepository` | Time-series sensor storage |
| `RealtimePublisher` | MQTT publishing for live data |
| `StateStore` | In-memory state with timestamps |
| `FleetProvisioner` | IoT thing provisioning |
| `BillingProvider` | Stripe integration |
| `Logger` | Logging abstraction |
| `LoggerFactory` | Logger creation |

## Use Cases

All in `signalk-application/src/main/java/com/myboat/signalk/application/usecase/`:

| Use Case | Input | Output |
|----------|-------|--------|
| `RegisterBoatUseCase` | tenantId, name, serialNumber | Boat + BoatCredentials |
| `GetBoatUseCase` | userId, boatId | Boat |
| `ListBoatsUseCase` | userId | List<Boat> |
| `RemoveBoatUseCase` | userId, boatId | void |
| `GetSubscriptionUseCase` | userId | SubscriptionInfo |
| `CreateCheckoutUseCase` | userId, tier, URLs | checkout URL |
| `CreateBillingPortalUseCase` | userId, returnUrl | portal URL |
| `CancelSubscriptionUseCase` | userId, immediately | void |
| `ProcessSensorReadingUseCase` | SensorReading | void |
| `GetHistoricalDataUseCase` | userId, boatId, path, from, to | List<SensorReading> |

## Common Tasks

### Adding a New Domain Model

1. Create the model in `signalk-domain/src/main/java/com/myboat/signalk/domain/model/`
2. If it's an entity, consider if it needs a typed ID value object
3. Add repository port interface in `domain.port.outbound` if persistence needed
4. Add adapter implementation in appropriate adapter module

### Adding a New Use Case

1. Create use case class in `signalk-application/src/main/java/com/myboat/signalk/application/usecase/`
2. Annotate with `@Named`
3. Inject required domain services via constructor with `@Inject`
4. Create Input/Output records if needed
5. Implement single `execute()` method that delegates to domain services

### Adding a New REST Endpoint

1. Add method to existing controller in `signalk-adapter-web` or create new controller
2. Inject the appropriate use case(s)
3. Map HTTP request to use case input, call execute, map output to response
4. Add exception handling in `GlobalExceptionHandler` if new exception types

### Adding a New Port Interface

1. Define interface in `signalk-domain/src/main/java/com/myboat/signalk/domain/port/outbound/`
2. Create adapter implementation in appropriate adapter module
3. Register as Spring bean (via `@Component` in adapter or `@Bean` in bootstrap)
4. Inject into domain services via their constructors in `DomainServiceConfig`

## Logging

The domain uses its own logging abstraction:

```java
// In domain service constructor:
public MyService(SomeRepository repo, LoggerFactory loggerFactory) {
    this.repo = repo;
    this.logger = loggerFactory.getLogger(MyService.class);
}

// Usage:
logger.info("Processing boat {}", boatId);
logger.debug("Calculated true wind: TWS={}, TWA={}", tws, twa);
```

The SLF4J implementation is in `signalk-bootstrap/src/main/java/com/myboat/signalk/infrastructure/logging/`.

## Testing

- **Domain tests**: Pure unit tests, no Spring context, mock ports
- **Application tests**: Test use cases with mocked domain services
- **Adapter tests**: Integration tests with `@SpringBootTest` or test containers
- **End-to-end tests**: Full stack with LocalStack or AWS dev environment

## Build Commands

```bash
# Full build
./mvnw clean package

# Skip tests
./mvnw clean package -DskipTests

# Run single module tests
./mvnw test -pl signalk-domain

# Run application locally
./mvnw spring-boot:run -pl signalk-bootstrap

# Build Docker image
docker build -t signalk-cloud-processor ./signalk-bootstrap
```

## Configuration

Main configuration in `signalk-bootstrap/src/main/resources/`:

- `application.yml` - Base config
- `application-local.yml` - Local dev (connects to AWS dev)
- `application-dev.yml` - AWS dev deployment
- `application-prod.yml` - AWS prod deployment

Key configuration classes:
- `AwsProperties` - All AWS service configuration
- `DomainServiceConfig` - Domain service bean definitions

## Infrastructure

Terraform in `terraform/`:

- `modules/networking` - VPC, subnets, NAT
- `modules/iot` - IoT Core policies, provisioning
- `modules/cognito` - User authentication
- `modules/dynamodb` - Tables and indexes
- `modules/timestream` - Time-series database
- `modules/ecs` - Fargate service
- `modules/monitoring` - CloudWatch, SNS alerts
- `modules/local-dev` - Developer IAM and certs

## Important Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM with dependency management |
| `signalk-domain/pom.xml` | Domain module - minimal deps |
| `signalk-bootstrap/pom.xml` | All runtime deps, Spring Boot plugin |
| `terraform/environments/dev/main.tf` | Dev environment entry point |
| `local-dev/setup-local-env.sh` | Local development setup |

## Gotchas

1. **Don't add Spring annotations to domain layer** - it must stay framework-free
2. **Use cases are thin** - if you're writing business logic in a use case, move it to a domain service
3. **Adapters call use cases** - not domain services (maintains proper dependency direction)
4. **Domain services get LoggerFactory via constructor** - not direct SLF4J imports
5. **TimeStream has eventual consistency** - recent writes may not appear immediately in queries
6. **IoT Core certificates** - each boat gets its own cert, don't share between boats
7. **DynamoDB GSIs** - queries must include the partition key of the GSI being used

## Pending Work

See the "PENDING" sections in the codebase for incomplete items:
- Real Stripe integration (currently mocked)
- DynamoDbOrganizationMemberRepository implementation
- Security configuration for Cognito JWT
- HTTPS/ACM certificate support
- ECS autoscaling
- CI/CD pipeline
- Unit tests
