# Domain Model

This document describes the domain model and business rules for SignalK Cloud.

## Table of Contents

1. [Core Concepts](#core-concepts)
2. [Entities and Value Objects](#entities-and-value-objects)
3. [Domain Services](#domain-services)
4. [Business Rules](#business-rules)
5. [SignalK Data Model](#signalk-data-model)

## Core Concepts

### Multi-Tenancy

SignalK Cloud is a multi-tenant SaaS application. Each **Organization** represents a tenant that can have multiple users and boats.

```
Organization (Tenant)
├── Owner (1)
├── Admins (0..n)
├── Members (0..n)
├── Viewers (0..n)
├── Boats (0..n)
└── Subscription
```

### SignalK

[SignalK](https://signalk.org/) is a universal marine data format. Boats with SignalK-compatible electronics send sensor data in a standardized format with paths like:

- `navigation.position` - GPS position
- `navigation.speedOverGround` - Speed in m/s
- `environment.wind.speedApparent` - Apparent wind speed
- `electrical.batteries.house.voltage` - Battery voltage

## Entities and Value Objects

### Value Objects

#### TenantId

Unique identifier for an organization/tenant.

```java
public record TenantId(String value) {
    public static TenantId of(String value);      // Validates and creates
    public static TenantId generate();            // Generates new UUID-based ID
}
```

Format: `org_` prefix + UUID (e.g., `org_550e8400-e29b-41d4-a716-446655440000`)

#### UserId

Unique identifier for a user.

```java
public record UserId(String value) {
    public static UserId of(String value);
    public static UserId generate();
}
```

Format: `user_` prefix + UUID

#### BoatId

Unique identifier for a boat.

```java
public record BoatId(String value) {
    public static BoatId of(String value);
    public static BoatId generate();
}
```

Format: `boat_` prefix + UUID

### Entities

#### Organization

The root aggregate for tenant data.

```java
public class Organization {
    private TenantId id;
    private String name;
    private SubscriptionTier tier;
    private SubscriptionStatus status;
    private String billingCustomerId;  // Stripe customer ID
    private Instant createdAt;
    private Instant updatedAt;
    
    // Business methods
    public boolean canAddBoat(int currentBoatCount);
    public boolean canAddUser(int currentUserCount);
    public boolean hasFeature(Feature feature);
    public int getRetentionDays();
}
```

#### OrganizationMember

Represents a user's membership in an organization.

```java
public class OrganizationMember {
    private TenantId tenantId;
    private UserId userId;
    private String email;
    private MemberRole role;
    private Instant joinedAt;
}
```

#### Boat

Represents a registered boat with IoT provisioning state.

```java
public class Boat {
    private BoatId id;
    private TenantId tenantId;
    private String name;
    private String serialNumber;
    private ProvisioningStatus provisioningStatus;
    private String iotThingName;
    private String iotCertificateArn;
    private Instant createdAt;
    private Instant updatedAt;
    
    // Business methods
    public boolean isActive();
    public boolean canReceiveData();
}
```

### Records (Immutable Data)

#### BoatCredentials

Credentials returned after boat provisioning.

```java
public record BoatCredentials(
    String certificatePem,
    String privateKeyPem,
    String rootCaPem,
    String iotEndpoint,
    String thingName
) {}
```

#### SensorReading

A single sensor data point.

```java
public record SensorReading(
    BoatId boatId,
    String path,           // SignalK path (e.g., "navigation.position")
    Instant timestamp,
    Object value,          // Can be number, object, string
    String source          // Source identifier (e.g., "gps", "wind")
) {}
```

### Enums

#### SubscriptionTier

```java
public enum SubscriptionTier {
    FREE(0, 1, 1, 7, Set.of(Feature.LIVE_DATA)),
    BASIC(9_99, 3, 3, 30, Set.of(Feature.LIVE_DATA, Feature.HISTORICAL_CHARTS)),
    PRO(24_99, 10, 10, 90, Set.of(Feature.LIVE_DATA, Feature.HISTORICAL_CHARTS, 
                                   Feature.POLAR_GENERATION, Feature.ALERTS)),
    UNLIMITED(49_99, Integer.MAX_VALUE, 25, 365, Set.of(Feature.values()));
    
    private final int priceInCents;
    private final int maxBoats;
    private final int maxUsers;
    private final int retentionDays;
    private final Set<Feature> features;
    
    public boolean allowsFeature(Feature feature);
    public boolean canHaveBoats(int count);
    public boolean canHaveUsers(int count);
}
```

#### SubscriptionStatus

```java
public enum SubscriptionStatus {
    ACTIVE,      // Subscription is current and paid
    TRIALING,    // In trial period
    PAST_DUE,    // Payment failed, grace period
    CANCELED,    // User canceled
    UNPAID,      // Payment failed, beyond grace period
    PAUSED       // Temporarily suspended
}
```

#### ProvisioningStatus

```java
public enum ProvisioningStatus {
    PENDING,         // Registration started
    PROVISIONING,    // IoT resources being created
    ACTIVE,          // Ready to receive data
    DEPROVISIONING,  // Being removed
    FAILED           // Provisioning failed
}
```

#### MemberRole

```java
public enum MemberRole {
    OWNER,   // Full control, billing access
    ADMIN,   // Manage boats and members
    MEMBER,  // View and interact
    VIEWER   // Read-only access
}
```

#### Feature

```java
public enum Feature {
    LIVE_DATA,           // Real-time sensor streaming
    HISTORICAL_CHARTS,   // View past data
    POLAR_GENERATION,    // Generate performance polars
    ALERTS               // Custom alert notifications
}
```

## Domain Services

### OrganizationService

Manages organization lifecycle and membership.

```java
public class OrganizationService {
    // Organization management
    Organization createOrganization(String name, UserId ownerId, String ownerEmail);
    Organization getOrganization(TenantId tenantId);
    void updateOrganization(Organization organization);
    void deleteOrganization(TenantId tenantId);
    
    // Member management
    void addMember(TenantId tenantId, UserId userId, String email, MemberRole role);
    void removeMember(TenantId tenantId, UserId userId);
    void updateMemberRole(TenantId tenantId, UserId userId, MemberRole newRole);
    List<OrganizationMember> getMembers(TenantId tenantId);
    
    // Lookup
    Optional<Organization> findOrganizationForUser(UserId userId);
}
```

### BoatService

Manages boat registration and provisioning.

```java
public class BoatService {
    // Registration (returns credentials for boat setup)
    BoatWithCredentials registerBoat(TenantId tenantId, String name, String serialNumber);
    
    // Queries
    Boat getBoat(BoatId boatId);
    List<Boat> getBoatsForTenant(TenantId tenantId);
    List<Boat> getBoatsForUser(UserId userId);  // Via membership
    
    // Lifecycle
    void removeBoat(BoatId boatId);
    void reprovisionBoat(BoatId boatId);  // Regenerate credentials
}
```

### SubscriptionService

Manages billing and subscriptions.

```java
public class SubscriptionService {
    // Subscription info
    SubscriptionInfo getSubscription(TenantId tenantId);
    
    // Billing operations (delegates to BillingProvider)
    String createCheckoutSession(TenantId tenantId, SubscriptionTier tier, 
                                  String successUrl, String cancelUrl);
    String createBillingPortalSession(TenantId tenantId, String returnUrl);
    void cancelSubscription(TenantId tenantId, boolean immediately);
    
    // Webhook handling
    void handleSubscriptionUpdated(String billingCustomerId, SubscriptionTier tier, 
                                    SubscriptionStatus status);
}
```

### SensorDataService

Processes incoming sensor data.

```java
public class SensorDataService {
    // Processing
    void processSensorReading(SensorReading reading);
    void processBatch(List<SensorReading> readings);
    
    // Queries
    List<SensorReading> getHistoricalData(BoatId boatId, String path, 
                                           Instant from, Instant to);
    SensorReading getLatestReading(BoatId boatId, String path);
    
    // Derived data
    void calculateAndPublishTrueWind(BoatId boatId);
}
```

### AuthorizationService

Handles access control decisions.

```java
public class AuthorizationService {
    // Boat access
    boolean canAccessBoat(UserId userId, BoatId boatId);
    boolean canModifyBoat(UserId userId, BoatId boatId);
    
    // Feature access
    boolean hasFeature(TenantId tenantId, Feature feature);
    void requireFeature(TenantId tenantId, Feature feature);  // Throws if not available
    
    // Data access
    boolean canAccessHistoricalData(UserId userId, BoatId boatId);
}
```

### TrueWindCalculator

Pure calculation service for true wind from apparent wind.

```java
public class TrueWindCalculator {
    /**
     * Calculate true wind from apparent wind, boat speed, and heading.
     *
     * @param apparentWindSpeed  Apparent wind speed (m/s)
     * @param apparentWindAngle  Apparent wind angle (radians, 0=bow, positive=starboard)
     * @param boatSpeed          Speed over ground (m/s)
     * @param heading            True heading (radians)
     * @return TrueWind containing TWS and TWA
     */
    TrueWind calculate(double apparentWindSpeed, double apparentWindAngle,
                       double boatSpeed, double heading);
    
    public record TrueWind(double trueWindSpeed, double trueWindAngle) {}
}
```

## Business Rules

### Subscription Limits

| Rule | Description |
|------|-------------|
| Boat limit | Organization cannot add boats beyond tier limit |
| User limit | Organization cannot add members beyond tier limit |
| Feature access | Features only available at appropriate tier |
| Data retention | Historical data auto-deleted after retention period |

### Provisioning Rules

| Rule | Description |
|------|-------------|
| Unique serial number | Serial numbers must be unique within organization |
| Active subscription | Cannot provision boats with CANCELED/UNPAID status |
| Certificate lifecycle | Certificates revoked when boat removed |

### Data Processing Rules

| Rule | Description |
|------|-------------|
| Rate limiting | Sensor data filtered by path-specific policies |
| Timestamp validation | Future timestamps rejected |
| Boat authorization | Data only accepted from provisioned boats |

### Sensor Filtering Policies

Different sensor types have different importance and update frequencies:

| Path | Policy | Rationale |
|------|--------|-----------|
| `navigation.position` | Every 10 seconds | GPS updates frequently, track important |
| `navigation.speedOverGround` | Every 5 seconds | Important for sailing |
| `navigation.headingTrue` | Every 5 seconds | Important for sailing |
| `electrical.batteries.*.voltage` | Every 1 min OR >0.1V change | Slow-changing but critical |
| `environment.depth.belowTransducer` | Every 30s OR >0.5m change | Safety critical |
| Default | Every 5 minutes | Reduce storage costs |

## SignalK Data Model

### Common Paths

```
navigation.
├── position                    # {latitude, longitude}
├── speedOverGround             # m/s
├── speedThroughWater           # m/s
├── headingTrue                 # radians
├── headingMagnetic             # radians
├── courseOverGroundTrue        # radians
└── attitude                    # {roll, pitch, yaw}

environment.
├── wind.
│   ├── speedApparent           # m/s
│   ├── speedTrue               # m/s (calculated)
│   ├── angleApparent           # radians
│   └── angleTrueWater          # radians (calculated)
├── depth.
│   ├── belowTransducer         # meters
│   └── belowKeel               # meters
├── water.
│   └── temperature             # Kelvin
└── outside.
    ├── temperature             # Kelvin
    └── pressure                # Pascals

electrical.
└── batteries.
    └── {id}.
        ├── voltage             # Volts
        ├── current             # Amps
        └── capacity.
            └── stateOfCharge   # ratio (0-1)

propulsion.
└── {id}.
    ├── revolutions             # Hz
    ├── temperature             # Kelvin
    └── oilPressure             # Pascals
```

### SignalK Delta Format

Boats publish deltas (changes) to IoT Core:

```json
{
  "context": "vessels.urn:mrn:imo:mmsi:123456789",
  "updates": [
    {
      "source": {
        "label": "gps",
        "type": "NMEA2000"
      },
      "timestamp": "2024-01-15T10:30:00.000Z",
      "values": [
        {
          "path": "navigation.position",
          "value": {
            "latitude": 43.0725,
            "longitude": -70.7624
          }
        },
        {
          "path": "navigation.speedOverGround",
          "value": 3.09
        }
      ]
    }
  ]
}
```

### Internal Representation

We flatten this to individual `SensorReading` records:

```java
new SensorReading(
    BoatId.of("boat_123"),
    "navigation.position",
    Instant.parse("2024-01-15T10:30:00.000Z"),
    Map.of("latitude", 43.0725, "longitude", -70.7624),
    "gps"
)
```

### True Wind Calculation

Apparent wind is what instruments measure. True wind is the actual wind independent of boat motion.

```
Vector math:
  True Wind = Apparent Wind - Boat Velocity

Given:
  AWS = Apparent Wind Speed
  AWA = Apparent Wind Angle (from bow)
  BSP = Boat Speed
  HDG = Heading

Calculate:
  TWS = √((AWS·cos(AWA) - BSP)² + (AWS·sin(AWA))²)
  TWA = atan2(AWS·sin(AWA), AWS·cos(AWA) - BSP)
```

This is implemented in `TrueWindCalculator` as a pure function with no dependencies.
