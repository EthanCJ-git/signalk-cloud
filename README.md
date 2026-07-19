# SignalK Cloud

A multi-tenant boat monitoring platform that ingests [SignalK](https://signalk.org/) sensor data from sailboats, processes it in real-time, and provides historical analytics.

## Overview

SignalK Cloud allows boat owners and organizations to:
- **Monitor boats in real-time** via MQTT streaming of sensor data (position, speed, wind, depth, battery, etc.)
- **View historical data** with configurable retention periods
- **Manage fleets** with multi-tenant organization support
- **Derive insights** like true wind calculations from apparent wind + boat motion

## Architecture

```
┌─────────────┐     MQTT      ┌──────────────┐     ┌─────────────┐
│  Boat with  │──────────────▶│  AWS IoT     │────▶│  Processor  │
│  SignalK    │   TLS/Certs   │  Core        │     │  (Fargate)  │
└─────────────┘               └──────────────┘     └──────┬──────┘
                                                          │
                    ┌─────────────────────────────────────┼─────────────────┐
                    │                                     │                 │
                    ▼                                     ▼                 ▼
             ┌─────────────┐                       ┌─────────────┐   ┌─────────────┐
             │  DynamoDB   │                       │ TimeStream  │   │  IoT Core   │
             │  (Orgs,     │                       │  (Sensor    │   │  (Live      │
             │   Boats)    │                       │   History)  │   │   Publish)  │
             └─────────────┘                       └─────────────┘   └──────┬──────┘
                    │                                     │                 │
                    └─────────────────┬───────────────────┘                 │
                                      │                                     │
                                      ▼                                     ▼
                               ┌─────────────┐                       ┌─────────────┐
                               │  REST API   │                       │   Browser   │
                               │  (Fargate)  │                       │ (MQTT/WSS,  │
                               └──────┬──────┘                       │   direct)   │
                                      │                               └──────┬──────┘
                                      ▼                                      │
                               ┌─────────────┐                              │
                               │   React     │◀─────────────────────────────┘
                               │   Frontend  │
                               └─────────────┘
```

Live data is delivered by the browser subscribing directly to IoT Core over
MQTT-over-WSS (Cognito Identity Pool credentials) — it never goes through the
REST API. See [ARCHITECTURE.md](./ARCHITECTURE.md) for detailed system design.

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| Architecture | Hexagonal (Ports & Adapters) |
| Auth | AWS Cognito |
| MQTT | AWS IoT Core |
| Time-series DB | AWS TimeStream |
| Document DB | AWS DynamoDB |
| Compute | AWS ECS Fargate |
| IaC | Terraform |
| Billing | Stripe (mocked) |

## Project Structure

```
signalk-cloud/
├── signalk-domain/           # Pure domain logic, no framework dependencies
├── signalk-application/      # Thin use case layer
├── signalk-adapters/
│   ├── signalk-adapter-mqtt/       # IoT Core MQTT
│   ├── signalk-adapter-timestream/ # TimeStream persistence
│   ├── signalk-adapter-dynamodb/   # DynamoDB persistence
│   ├── signalk-adapter-iot/        # Fleet provisioning
│   ├── signalk-adapter-billing/    # Stripe integration
│   └── signalk-adapter-web/        # REST API
├── signalk-bootstrap/        # Spring Boot assembly
├── terraform/                # Infrastructure as Code
└── local-dev/                # Local development tools
```

## Quick Start

### Prerequisites

- Java 21
- Maven 3.9+
- AWS CLI configured with appropriate credentials
- Terraform 1.6+

### Local Development (connecting to AWS dev)

```bash
# 1. Deploy dev infrastructure (if not already done)
cd terraform/environments/dev
terraform init && terraform apply

# 2. Setup local environment
cd ../../../local-dev
./setup-local-env.sh

# 3. Run the application
./run-local.sh
```

### Build

```bash
./mvnw clean package
```

### Run Tests

```bash
./mvnw test
```

## Documentation

| Document | Description |
|----------|-------------|
| [ARCHITECTURE.md](./ARCHITECTURE.md) | System design, components, data flow |
| [CLAUDE.md](./CLAUDE.md) | Instructions for Claude Code AI assistant |
| [docs/DOMAIN.md](./docs/DOMAIN.md) | Domain model and business rules |
| [docs/API.md](./docs/API.md) | REST API reference |
| [docs/INFRASTRUCTURE.md](./docs/INFRASTRUCTURE.md) | AWS infrastructure details |
| [docs/DEVELOPMENT.md](./docs/DEVELOPMENT.md) | Development workflows |
| [docs/DEPLOYMENT.md](./docs/DEPLOYMENT.md) | Deployment procedures |

## Subscription Tiers

| Tier | Price | Boats | Users | Retention | Features |
|------|-------|-------|-------|-----------|----------|
| Free | $0 | 1 | 1 | 7 days | Live data |
| Basic | $9.99/mo | 3 | 3 | 30 days | + Historical charts |
| Pro | $24.99/mo | 10 | 10 | 90 days | + Polar generation, Alerts |
| Unlimited | $49.99/mo | ∞ | 25 | 365 days | All features |

## License

Proprietary - All rights reserved
