# REST API Reference

This document describes the REST API for SignalK Cloud.

## Base URL

```
Production: https://api.signalk-cloud.com
Development: https://api.dev.signalk-cloud.com
Local: http://localhost:8080
```

## Authentication

All API requests require a valid JWT token from AWS Cognito.

```http
Authorization: Bearer <jwt_token>
```

### Token Claims

The JWT contains these relevant claims:

| Claim | Description |
|-------|-------------|
| `sub` | User ID (maps to UserId) |
| `custom:tenant_id` | Organization ID (maps to TenantId) |
| `email` | User's email address |

## Error Responses

All errors follow this format:

```json
{
  "error": "ERROR_CODE",
  "message": "Human-readable description",
  "timestamp": "2024-01-15T10:30:00Z",
  "path": "/api/boats/boat_123"
}
```

### Error Codes

| HTTP Status | Error Code | Description |
|-------------|------------|-------------|
| 400 | `VALIDATION_ERROR` | Invalid request body or parameters |
| 401 | `UNAUTHORIZED` | Missing or invalid authentication |
| 403 | `FORBIDDEN` | Authenticated but not authorized |
| 404 | `NOT_FOUND` | Resource does not exist |
| 409 | `CONFLICT` | Resource conflict (e.g., duplicate) |
| 422 | `LIMIT_EXCEEDED` | Subscription limit reached |
| 500 | `INTERNAL_ERROR` | Server error |

---

## Boats

### List Boats

Returns all boats accessible to the authenticated user.

```http
GET /api/boats
```

**Response: 200 OK**

```json
{
  "boats": [
    {
      "id": "boat_550e8400-e29b-41d4-a716-446655440000",
      "tenantId": "org_123",
      "name": "Sea Breeze",
      "serialNumber": "SB-2024-001",
      "provisioningStatus": "ACTIVE",
      "iotThingName": "signalk-cloud-dev-boat-550e8400",
      "createdAt": "2024-01-10T08:00:00Z",
      "updatedAt": "2024-01-10T08:05:00Z"
    }
  ]
}
```

### Get Boat

Returns a single boat by ID.

```http
GET /api/boats/{boatId}
```

**Parameters:**

| Name | Type | Description |
|------|------|-------------|
| `boatId` | path | Boat ID (e.g., `boat_550e8400...`) |

**Response: 200 OK**

```json
{
  "id": "boat_550e8400-e29b-41d4-a716-446655440000",
  "tenantId": "org_123",
  "name": "Sea Breeze",
  "serialNumber": "SB-2024-001",
  "provisioningStatus": "ACTIVE",
  "iotThingName": "signalk-cloud-dev-boat-550e8400",
  "createdAt": "2024-01-10T08:00:00Z",
  "updatedAt": "2024-01-10T08:05:00Z"
}
```

**Errors:**

| Status | Code | Condition |
|--------|------|-----------|
| 403 | `FORBIDDEN` | User not in boat's organization |
| 404 | `NOT_FOUND` | Boat does not exist |

### Register Boat

Registers a new boat and provisions IoT credentials.

```http
POST /api/boats
```

**Request:**

```json
{
  "name": "Sea Breeze",
  "serialNumber": "SB-2024-001"
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `name` | string | Yes | Display name for the boat |
| `serialNumber` | string | Yes | Unique identifier (e.g., HIN) |

**Response: 201 Created**

```json
{
  "boat": {
    "id": "boat_550e8400-e29b-41d4-a716-446655440000",
    "tenantId": "org_123",
    "name": "Sea Breeze",
    "serialNumber": "SB-2024-001",
    "provisioningStatus": "ACTIVE",
    "iotThingName": "signalk-cloud-dev-boat-550e8400",
    "createdAt": "2024-01-10T08:00:00Z",
    "updatedAt": "2024-01-10T08:05:00Z"
  },
  "credentials": {
    "certificatePem": "-----BEGIN CERTIFICATE-----\n...\n-----END CERTIFICATE-----",
    "privateKeyPem": "-----BEGIN RSA PRIVATE KEY-----\n...\n-----END RSA PRIVATE KEY-----",
    "rootCaPem": "-----BEGIN CERTIFICATE-----\n...\n-----END CERTIFICATE-----",
    "iotEndpoint": "a1b2c3d4e5f6g7-ats.iot.us-east-1.amazonaws.com",
    "thingName": "signalk-cloud-dev-boat-550e8400"
  }
}
```

**Important:** The `credentials` object is returned **only once** at registration. Store these securely on the boat; they cannot be retrieved again.

**Errors:**

| Status | Code | Condition |
|--------|------|-----------|
| 403 | `FORBIDDEN` | User is MEMBER or VIEWER (cannot register) |
| 409 | `CONFLICT` | Serial number already registered |
| 422 | `LIMIT_EXCEEDED` | Boat limit reached for subscription tier |

### Remove Boat

Removes a boat and revokes its IoT credentials.

```http
DELETE /api/boats/{boatId}
```

**Parameters:**

| Name | Type | Description |
|------|------|-------------|
| `boatId` | path | Boat ID |

**Response: 204 No Content**

**Errors:**

| Status | Code | Condition |
|--------|------|-----------|
| 403 | `FORBIDDEN` | User is MEMBER or VIEWER |
| 404 | `NOT_FOUND` | Boat does not exist |

---

## Sensor Data

### Get Historical Data

Returns historical sensor readings for a specific path.

```http
GET /api/boats/{boatId}/data/{path}
```

**Parameters:**

| Name | Type | Description |
|------|------|-------------|
| `boatId` | path | Boat ID |
| `path` | path | SignalK path (URL-encoded, e.g., `navigation.position`) |
| `from` | query | Start time (ISO 8601) |
| `to` | query | End time (ISO 8601) |
| `limit` | query | Max records (default: 1000, max: 10000) |

**Example:**

```http
GET /api/boats/boat_123/data/navigation.position?from=2024-01-15T00:00:00Z&to=2024-01-15T23:59:59Z
```

**Response: 200 OK**

```json
{
  "boatId": "boat_123",
  "path": "navigation.position",
  "from": "2024-01-15T00:00:00Z",
  "to": "2024-01-15T23:59:59Z",
  "readings": [
    {
      "timestamp": "2024-01-15T10:30:00Z",
      "value": {
        "latitude": 43.0725,
        "longitude": -70.7624
      },
      "source": "gps"
    },
    {
      "timestamp": "2024-01-15T10:30:10Z",
      "value": {
        "latitude": 43.0726,
        "longitude": -70.7620
      },
      "source": "gps"
    }
  ]
}
```

**Errors:**

| Status | Code | Condition |
|--------|------|-----------|
| 403 | `FORBIDDEN` | User not authorized for boat |
| 403 | `FEATURE_NOT_AVAILABLE` | HISTORICAL_CHARTS feature required |
| 404 | `NOT_FOUND` | Boat does not exist |

### Get Latest Reading

Returns the most recent reading for a path.

```http
GET /api/boats/{boatId}/data/{path}/latest
```

**Response: 200 OK**

```json
{
  "boatId": "boat_123",
  "path": "navigation.position",
  "timestamp": "2024-01-15T10:35:00Z",
  "value": {
    "latitude": 43.0730,
    "longitude": -70.7615
  },
  "source": "gps"
}
```

---

## Subscription

### Get Subscription

Returns the current subscription status for the user's organization.

```http
GET /api/subscription
```

**Response: 200 OK**

```json
{
  "tenantId": "org_123",
  "tier": "PRO",
  "status": "ACTIVE",
  "currentPeriodEnd": "2024-02-15T00:00:00Z",
  "limits": {
    "maxBoats": 10,
    "maxUsers": 10,
    "retentionDays": 90,
    "currentBoats": 3,
    "currentUsers": 2
  },
  "features": [
    "LIVE_DATA",
    "HISTORICAL_CHARTS",
    "POLAR_GENERATION",
    "ALERTS"
  ]
}
```

### Create Checkout Session

Creates a Stripe Checkout session for upgrading/subscribing.

```http
POST /api/subscription/checkout
```

**Request:**

```json
{
  "tier": "PRO",
  "successUrl": "https://app.signalk-cloud.com/subscription/success",
  "cancelUrl": "https://app.signalk-cloud.com/subscription/cancel"
}
```

**Response: 200 OK**

```json
{
  "checkoutUrl": "https://checkout.stripe.com/c/pay/cs_test_..."
}
```

Redirect the user to `checkoutUrl` to complete payment.

### Create Billing Portal Session

Creates a Stripe Billing Portal session for managing subscription.

```http
POST /api/subscription/portal
```

**Request:**

```json
{
  "returnUrl": "https://app.signalk-cloud.com/settings"
}
```

**Response: 200 OK**

```json
{
  "portalUrl": "https://billing.stripe.com/p/session/..."
}
```

### Cancel Subscription

Cancels the current subscription.

```http
POST /api/subscription/cancel
```

**Request:**

```json
{
  "immediately": false
}
```

| Field | Type | Description |
|-------|------|-------------|
| `immediately` | boolean | If true, cancel now. If false, cancel at period end. |

**Response: 200 OK**

```json
{
  "status": "CANCELED",
  "effectiveDate": "2024-02-15T00:00:00Z"
}
```

**Errors:**

| Status | Code | Condition |
|--------|------|-----------|
| 403 | `FORBIDDEN` | User is not OWNER |

---

## Webhooks

### Stripe Webhook

Receives subscription events from Stripe.

```http
POST /webhooks/stripe
```

**Headers:**

```http
Stripe-Signature: t=1234567890,v1=...
```

**Events Handled:**

| Event | Action |
|-------|--------|
| `customer.subscription.created` | Activate subscription |
| `customer.subscription.updated` | Update tier/status |
| `customer.subscription.deleted` | Mark as canceled |
| `invoice.payment_failed` | Mark as past_due |

---

## Live Data (WebSocket)

For real-time sensor data, connect via WebSocket to IoT Core. This is the
adopted approach for live delivery (see [ARCHITECTURE.md](../ARCHITECTURE.md#live-data-delivery-browser--iot-core));
there is no app-hosted WebSocket server — clients connect straight to IoT Core.

### Connection

```javascript
// Using AWS IoT SDK
const client = new mqtt.MqttClient();
await client.connect({
  host: 'a1b2c3d4e5f6g7-ats.iot.us-east-1.amazonaws.com',
  // Authentication via Cognito Identity Pool
});
```

### Topics

| Topic | Direction | Description |
|-------|-----------|-------------|
| `boats/{boatId}/live/#` | Subscribe | Processed sensor data |
| `boats/{boatId}/live/navigation/position` | Subscribe | Position updates |
| `boats/{boatId}/live/environment/wind/speedTrue` | Subscribe | True wind (calculated) |

### Message Format

```json
{
  "boatId": "boat_123",
  "path": "navigation.position",
  "timestamp": "2024-01-15T10:30:00Z",
  "value": {
    "latitude": 43.0725,
    "longitude": -70.7624
  },
  "source": "gps"
}
```

---

## Rate Limits

| Endpoint | Limit |
|----------|-------|
| All endpoints | 100 requests/minute per user |
| `POST /api/boats` | 10 requests/hour per organization |
| `GET /api/boats/{id}/data/*` | 60 requests/minute per user |

Rate limit headers:

```http
X-RateLimit-Limit: 100
X-RateLimit-Remaining: 95
X-RateLimit-Reset: 1705312800
```

---

## SDK Examples

### JavaScript/TypeScript

```typescript
import { SignalKCloudClient } from '@signalk-cloud/sdk';

const client = new SignalKCloudClient({
  baseUrl: 'https://api.signalk-cloud.com',
  token: cognitoSession.getIdToken().getJwtToken()
});

// List boats
const boats = await client.boats.list();

// Register boat
const { boat, credentials } = await client.boats.register({
  name: 'Sea Breeze',
  serialNumber: 'SB-2024-001'
});

// Get historical data
const data = await client.data.getHistory(boat.id, 'navigation.position', {
  from: new Date('2024-01-15'),
  to: new Date('2024-01-16')
});
```

### cURL

```bash
# List boats
curl -H "Authorization: Bearer $TOKEN" \
  https://api.signalk-cloud.com/api/boats

# Register boat
curl -X POST \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Sea Breeze","serialNumber":"SB-2024-001"}' \
  https://api.signalk-cloud.com/api/boats

# Get historical data
curl -H "Authorization: Bearer $TOKEN" \
  "https://api.signalk-cloud.com/api/boats/boat_123/data/navigation.position?from=2024-01-15T00:00:00Z&to=2024-01-15T23:59:59Z"
```
