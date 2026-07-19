# Development Guide

This document covers development workflows for SignalK Cloud.

## Table of Contents

1. [Prerequisites](#prerequisites)
2. [Local Setup](#local-setup)
3. [Project Structure](#project-structure)
4. [Development Workflow](#development-workflow)
5. [Testing](#testing)
6. [Debugging](#debugging)
7. [Code Style](#code-style)

## Prerequisites

### Required Tools

| Tool | Version | Purpose |
|------|---------|---------|
| Java | 21+ | Runtime |
| Maven | 3.9+ | Build tool |
| AWS CLI | 2.x | AWS access |
| Terraform | 1.6+ | Infrastructure |
| Docker | Latest | Container builds |
| jq | Latest | JSON processing (for scripts) |

### Optional Tools

| Tool | Purpose |
|------|---------|
| IntelliJ IDEA | Recommended IDE |
| mosquitto-clients | MQTT testing |
| AWS SAM CLI | Local Lambda testing |

### AWS Access

You need AWS credentials with access to the dev environment:

```bash
# Configure AWS CLI
aws configure --profile signalk-dev

# Verify access
aws sts get-caller-identity --profile signalk-dev
```

## Local Setup

### 1. Clone Repository

```bash
git clone https://github.com/yourorg/signalk-cloud.git
cd signalk-cloud
```

### 2. Build Project

```bash
./mvnw clean package -DskipTests
```

### 3. Setup Local Environment

```bash
cd local-dev
chmod +x *.sh
./setup-local-env.sh
```

This downloads IoT certificates and generates `.env` with configuration.

### 4. Run Application

```bash
./run-local.sh
```

Or with Maven directly:

```bash
source local-dev/.env
./mvnw spring-boot:run -pl signalk-bootstrap
```

### 5. Verify

```bash
# Health check
curl http://localhost:8080/actuator/health

# Should return:
# {"status":"UP","components":{...}}
```

## Project Structure

### Module Overview

```
signalk-cloud/
├── signalk-domain/           # Pure domain logic
│   └── pom.xml               # Minimal deps (none)
│
├── signalk-application/      # Use cases
│   └── pom.xml               # Depends on: domain
│
├── signalk-adapters/
│   ├── signalk-adapter-web/        # REST controllers
│   ├── signalk-adapter-mqtt/       # IoT Core MQTT
│   ├── signalk-adapter-timestream/ # TimeStream repo
│   ├── signalk-adapter-dynamodb/   # DynamoDB repos
│   ├── signalk-adapter-iot/        # Fleet provisioner
│   └── signalk-adapter-billing/    # Stripe (mocked)
│
├── signalk-bootstrap/        # Spring Boot assembly
│   └── pom.xml               # All runtime deps
│
├── terraform/                # Infrastructure
├── local-dev/                # Local dev tools
└── docs/                     # Documentation
```

### Key Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM, dependency management |
| `signalk-bootstrap/src/main/resources/application-local.yml` | Local config |
| `signalk-bootstrap/src/main/java/.../config/DomainServiceConfig.java` | Domain wiring |
| `local-dev/.env` | Environment variables (generated) |

## Development Workflow

### Adding a Feature

#### 1. Domain Layer Changes

Start with the domain if adding business logic:

```bash
# Edit domain model
vim signalk-domain/src/main/java/com/myboat/signalk/domain/model/NewModel.java

# Add domain service
vim signalk-domain/src/main/java/com/myboat/signalk/domain/service/NewService.java

# Add port interface if external dependency needed
vim signalk-domain/src/main/java/com/myboat/signalk/domain/port/outbound/NewRepository.java
```

#### 2. Application Layer

Add use case if it's a new user action:

```java
// signalk-application/src/main/java/com/myboat/signalk/application/usecase/NewFeatureUseCase.java
@Named
public class NewFeatureUseCase {
    private final NewService newService;
    
    @Inject
    public NewFeatureUseCase(NewService newService) {
        this.newService = newService;
    }
    
    public Output execute(Input input) {
        return newService.doSomething(input.value());
    }
    
    public record Input(String value) {}
    public record Output(String result) {}
}
```

#### 3. Adapter Layer

Add infrastructure implementation:

```java
// signalk-adapter-dynamodb/src/main/java/.../DynamoDbNewRepository.java
@Component
public class DynamoDbNewRepository implements NewRepository {
    // Implementation
}
```

#### 4. Wire in Bootstrap

If domain service needs new dependencies:

```java
// signalk-bootstrap/src/main/java/.../config/DomainServiceConfig.java
@Bean
public NewService newService(
        NewRepository newRepository,
        LoggerFactory loggerFactory) {
    return new NewService(newRepository, loggerFactory);
}
```

#### 5. Expose via API

```java
// signalk-adapter-web/src/main/java/.../NewController.java
@RestController
@RequestMapping("/api/new")
public class NewController {
    private final NewFeatureUseCase useCase;
    
    @PostMapping
    public ResponseEntity<Output> create(@RequestBody Input input) {
        return ResponseEntity.ok(useCase.execute(input));
    }
}
```

### Hot Reload

For faster development, use Spring Boot DevTools:

```xml
<!-- Already in signalk-bootstrap/pom.xml -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <optional>true</optional>
</dependency>
```

Changes to classes trigger automatic restart.

### IntelliJ Setup

1. **Import Project:** File → Open → select `pom.xml`
2. **Set JDK:** Project Structure → Project → SDK → Java 21
3. **Run Configuration:** Use `.idea/runConfigurations/Local_Dev.xml`
4. **Enable Annotation Processing:** Settings → Build → Compiler → Annotation Processors

## Testing

### Test Categories

| Type | Location | Purpose |
|------|----------|---------|
| Unit | `src/test/java` in each module | Test individual classes |
| Integration | `signalk-bootstrap/src/test` | Test with Spring context |
| E2E | Separate test suite | Full stack tests |

### Running Tests

```bash
# All tests
./mvnw test

# Single module
./mvnw test -pl signalk-domain

# Single test class
./mvnw test -pl signalk-domain -Dtest=OrganizationServiceTest

# Integration tests
./mvnw verify -pl signalk-bootstrap
```

### Domain Tests

Pure unit tests with mocked ports:

```java
class OrganizationServiceTest {
    private OrganizationService service;
    private OrganizationRepository mockRepo;
    
    @BeforeEach
    void setUp() {
        mockRepo = mock(OrganizationRepository.class);
        LoggerFactory loggerFactory = mock(LoggerFactory.class);
        when(loggerFactory.getLogger(any())).thenReturn(mock(Logger.class));
        
        service = new OrganizationService(mockRepo, loggerFactory);
    }
    
    @Test
    void createOrganization_withValidInput_savesOrganization() {
        // Given
        String name = "Test Org";
        UserId ownerId = UserId.generate();
        
        // When
        Organization org = service.createOrganization(name, ownerId, "owner@test.com");
        
        // Then
        verify(mockRepo).save(any(Organization.class));
        assertThat(org.getName()).isEqualTo(name);
        assertThat(org.getTier()).isEqualTo(SubscriptionTier.FREE);
    }
}
```

### Integration Tests

```java
@SpringBootTest
@ActiveProfiles("test")
class BoatControllerIntegrationTest {
    @Autowired
    private TestRestTemplate restTemplate;
    
    @Test
    void registerBoat_withValidRequest_returns201() {
        // Given
        var request = Map.of("name", "Test Boat", "serialNumber", "TB-001");
        
        // When
        var response = restTemplate.postForEntity("/api/boats", request, Map.class);
        
        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }
}
```

### Test Configuration

```yaml
# signalk-bootstrap/src/test/resources/application-test.yml
aws:
  dynamodb:
    organizations-table: test-organizations
  timestream:
    database: test-db
    table: test-sensors
```

## Debugging

### Application Logging

Set log levels in `application-local.yml`:

```yaml
logging:
  level:
    com.myboat: DEBUG
    software.amazon.awssdk: DEBUG
    org.springframework.web: DEBUG
```

### MQTT Debugging

Monitor IoT Core messages:

```bash
# In AWS Console: IoT Core → Test → MQTT test client
# Subscribe to: boats/+/raw/#
# Or: boats/+/live/#
```

### DynamoDB Inspection

```bash
# List items
aws dynamodb scan --table-name signalk-cloud-dev-boats

# Get specific item
aws dynamodb get-item \
  --table-name signalk-cloud-dev-boats \
  --key '{"boatId": {"S": "boat_123"}}'
```

### TimeStream Queries

```bash
# Query recent data
aws timestream-query query \
  --query-string "SELECT * FROM signalk_cloud_dev_boatdata.sensors 
                  WHERE boat_id = 'boat_123' 
                  ORDER BY time DESC 
                  LIMIT 10"
```

### Remote Debugging

For debugging Fargate tasks:

```bash
# Enable in task definition
"portMappings": [
  {"containerPort": 5005, "protocol": "tcp"}
]

# JVM options
-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
```

### Simulate Boat Data

```bash
cd local-dev
./simulate-boat.sh test-boat-1
```

## Code Style

### General Guidelines

- **No business logic in controllers** - delegate to use cases
- **No Spring in domain** - keep it framework-free
- **Thin use cases** - delegate to domain services
- **Explicit dependencies** - constructor injection, no field injection

### Naming Conventions

| Type | Convention | Example |
|------|------------|---------|
| Package | lowercase | `com.myboat.signalk.domain.model` |
| Class | PascalCase | `OrganizationService` |
| Method | camelCase | `registerBoat()` |
| Constant | UPPER_SNAKE | `MAX_RETRY_COUNT` |
| Test | methodName_condition_expectedBehavior | `registerBoat_withValidInput_savesBoat` |

### Formatting

Using standard Java formatting. Key rules:

- 4-space indentation
- 120 character line limit
- Braces on same line
- Blank line between methods

### Documentation

```java
/**
 * Registers a new boat and provisions IoT credentials.
 *
 * @param tenantId the organization to register the boat under
 * @param name display name for the boat
 * @param serialNumber unique identifier (e.g., HIN)
 * @return the registered boat with IoT credentials
 * @throws BoatLimitExceededException if organization is at capacity
 */
public BoatWithCredentials registerBoat(TenantId tenantId, String name, String serialNumber) {
    // ...
}
```

### Git Workflow

```bash
# Feature branch
git checkout -b feature/add-alerts

# Commit messages
git commit -m "feat(domain): add Alert entity and AlertService"
git commit -m "fix(mqtt): handle disconnection gracefully"
git commit -m "docs: update API documentation"

# Push and create PR
git push -u origin feature/add-alerts
```

Commit message prefixes:
- `feat:` - New feature
- `fix:` - Bug fix
- `refactor:` - Code change that neither fixes nor adds
- `docs:` - Documentation only
- `test:` - Adding or updating tests
- `chore:` - Build, CI, or other maintenance
