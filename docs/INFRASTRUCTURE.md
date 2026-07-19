# Infrastructure

This document describes the AWS infrastructure for SignalK Cloud.

## Table of Contents

1. [Overview](#overview)
2. [Terraform Structure](#terraform-structure)
3. [AWS Services](#aws-services)
4. [Networking](#networking)
5. [Security](#security)
6. [Monitoring](#monitoring)
7. [Cost Considerations](#cost-considerations)

## Overview

SignalK Cloud runs entirely on AWS using serverless and managed services to minimize operational overhead.

```
┌─────────────────────────────────────────────────────────────────────────┐
│                              AWS Account                                 │
│                                                                          │
│  ┌─────────────────────────────────────────────────────────────────────┐│
│  │                              VPC                                     ││
│  │  ┌─────────────────┐          ┌─────────────────┐                   ││
│  │  │  Public Subnet  │          │  Public Subnet  │                   ││
│  │  │  (AZ-a)         │          │  (AZ-b)         │                   ││
│  │  │  ┌───────────┐  │          │  ┌───────────┐  │                   ││
│  │  │  │    ALB    │  │          │  │    ALB    │  │                   ││
│  │  │  └───────────┘  │          │  └───────────┘  │                   ││
│  │  │  ┌───────────┐  │          │  ┌───────────┐  │                   ││
│  │  │  │  NAT GW   │  │          │  │  NAT GW   │  │                   ││
│  │  │  └───────────┘  │          │  └───────────┘  │                   ││
│  │  └─────────────────┘          └─────────────────┘                   ││
│  │                                                                      ││
│  │  ┌─────────────────┐          ┌─────────────────┐                   ││
│  │  │ Private Subnet  │          │ Private Subnet  │                   ││
│  │  │  (AZ-a)         │          │  (AZ-b)         │                   ││
│  │  │  ┌───────────┐  │          │  ┌───────────┐  │                   ││
│  │  │  │  Fargate  │  │          │  │  Fargate  │  │                   ││
│  │  │  │   Task    │  │          │  │   Task    │  │                   ││
│  │  │  └───────────┘  │          │  └───────────┘  │                   ││
│  │  └─────────────────┘          └─────────────────┘                   ││
│  └─────────────────────────────────────────────────────────────────────┘│
│                                                                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐ │
│  │   IoT Core   │  │   DynamoDB   │  │  TimeStream  │  │   Cognito    │ │
│  │   (MQTT)     │  │   (Tables)   │  │  (Sensors)   │  │   (Auth)     │ │
│  └──────────────┘  └──────────────┘  └──────────────┘  └──────────────┘ │
│                                                                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐                   │
│  │     ECR      │  │  CloudWatch  │  │     SNS      │                   │
│  │   (Images)   │  │   (Logs)     │  │  (Alerts)    │                   │
│  └──────────────┘  └──────────────┘  └──────────────┘                   │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

## Terraform Structure

```
terraform/
├── main.tf                 # Root module, locals, data sources
├── variables.tf            # Input variables
├── outputs.tf              # Output values
├── versions.tf             # Provider versions
├── terraform.tfvars.example
│
├── modules/
│   ├── networking/         # VPC, subnets, NAT, VPC endpoints
│   ├── iot/                # IoT Core policies, provisioning
│   ├── cognito/            # User Pool, Identity Pool
│   ├── dynamodb/           # Tables and GSIs
│   ├── timestream/         # Database and table
│   ├── ecs/                # Fargate cluster, service, ALB
│   ├── monitoring/         # CloudWatch, SNS
│   └── local-dev/          # Developer IAM and certs
│
└── environments/
    ├── dev/
    │   └── main.tf         # Dev environment config
    └── prod/
        └── main.tf         # Prod environment config
```

### State Management

Terraform state is stored in S3 with DynamoDB locking:

```hcl
terraform {
  backend "s3" {
    bucket         = "signalk-cloud-terraform-state"
    key            = "signalk-cloud/dev/terraform.tfstate"
    region         = "us-east-1"
    dynamodb_table = "terraform-locks"
    encrypt        = true
  }
}
```

**Prerequisites:**

```bash
# Create state bucket (one-time)
aws s3 mb s3://signalk-cloud-terraform-state --region us-east-1
aws s3api put-bucket-versioning \
  --bucket signalk-cloud-terraform-state \
  --versioning-configuration Status=Enabled

# Create lock table (one-time)
aws dynamodb create-table \
  --table-name terraform-locks \
  --attribute-definitions AttributeName=LockID,AttributeType=S \
  --key-schema AttributeName=LockID,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST
```

## AWS Services

### IoT Core

Handles MQTT communication with boats.

**Resources:**

| Resource | Purpose |
|----------|---------|
| Thing Type | `signalk-cloud-{env}-boat` - Type for all boat things |
| Boat Policy | Allows boats to publish to their topics |
| Processor Policy | Allows processor to subscribe to all boat topics |
| Fleet Provisioning Template | Auto-provisions new boats |

**Topic Structure:**

```
boats/{thingName}/raw/{path}     # Boat publishes raw data
boats/{thingName}/live/{path}    # Processor publishes processed data
boats/{thingName}/commands/{cmd} # Commands to boat
```

**Boat Policy:**

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": "iot:Connect",
      "Resource": "arn:aws:iot:*:*:client/${iot:Connection.Thing.ThingName}"
    },
    {
      "Effect": "Allow",
      "Action": "iot:Publish",
      "Resource": "arn:aws:iot:*:*:topic/boats/${iot:Connection.Thing.ThingName}/raw/*"
    },
    {
      "Effect": "Allow",
      "Action": ["iot:Subscribe", "iot:Receive"],
      "Resource": "arn:aws:iot:*:*:topic/boats/${iot:Connection.Thing.ThingName}/commands/*"
    }
  ]
}
```

### DynamoDB

Stores entities with on-demand capacity.

**Tables:**

| Table | Partition Key | Sort Key | GSIs |
|-------|---------------|----------|------|
| `{prefix}-organizations` | `tenantId` | - | `BillingCustomerIndex` (billingCustomerId) |
| `{prefix}-organization-members` | `tenantId` | `userId` | `UserIndex` (userId) |
| `{prefix}-boats` | `boatId` | - | `TenantIndex` (tenantId), `ThingNameIndex` (iotThingName) |

**Common Settings:**

- Billing: PAY_PER_REQUEST (on-demand)
- Point-in-time recovery: Enabled
- Encryption: AWS managed keys

### TimeStream

Stores time-series sensor data.

**Database:** `signalk_cloud_{env}_boatdata`

**Table:** `sensors`

| Column | Type | Description |
|--------|------|-------------|
| `boat_id` | Dimension | Boat identifier |
| `path` | Dimension | SignalK path |
| `source` | Dimension | Data source |
| `value` | Measure (DOUBLE) | Sensor value |
| `time` | Time | Millisecond precision |

**Retention:**

| Environment | Memory Store | Magnetic Store |
|-------------|--------------|----------------|
| Dev | 24 hours | 90 days |
| Prod | 24 hours | 365 days |

### Cognito

Handles user authentication.

**User Pool:**

- Email-based authentication
- Auto-verify email
- Password policy: 8+ chars, mixed case, numbers, symbols
- Custom attribute: `tenant_id`

**Identity Pool:**

- Authenticated users get temporary AWS credentials
- Allows IoT Core subscription for live data

**Authenticated Role Permissions:**

```json
{
  "Effect": "Allow",
  "Action": ["iot:Connect"],
  "Resource": "arn:aws:iot:*:*:client/${cognito-identity.amazonaws.com:sub}"
},
{
  "Effect": "Allow",
  "Action": ["iot:Subscribe", "iot:Receive"],
  "Resource": "arn:aws:iot:*:*:topicfilter/boats/*/live/*"
}
```

### ECS Fargate

Runs the processor application.

**Cluster:** `{prefix}-cluster`

**Service Configuration:**

| Setting | Dev | Prod |
|---------|-----|------|
| CPU | 256 (.25 vCPU) | 512 (.5 vCPU) |
| Memory | 512 MB | 1024 MB |
| Desired count | 1 | 2 |
| Min healthy | 50% | 100% |

**Task Role Permissions:**

- DynamoDB: Full CRUD on all tables
- TimeStream: Write and query
- IoT Core: Full access for provisioning
- Secrets Manager: Read processor certificate

### Application Load Balancer

Routes traffic to Fargate tasks.

**Configuration:**

- HTTP listener (port 80) → redirects to HTTPS
- HTTPS listener (port 443) → target group
- Health check: `GET /actuator/health`

**Security Group:**

- Inbound: 80, 443 from anywhere
- Outbound: All to VPC

## Networking

### VPC Design

```
VPC CIDR: 10.0.0.0/16

Public Subnets:
  - 10.0.1.0/24 (AZ-a) - ALB, NAT Gateway
  - 10.0.2.0/24 (AZ-b) - ALB, NAT Gateway

Private Subnets:
  - 10.0.11.0/24 (AZ-a) - Fargate tasks
  - 10.0.12.0/24 (AZ-b) - Fargate tasks
```

### VPC Endpoints

Reduce NAT costs and improve latency:

| Endpoint | Type | Purpose |
|----------|------|---------|
| DynamoDB | Gateway | Table access |
| S3 | Gateway | ECR image layers |
| ECR (api, dkr) | Interface | Container registry |
| Logs | Interface | CloudWatch Logs |
| Secrets Manager | Interface | Processor certs |

### NAT Gateway

One NAT Gateway per AZ for:
- IoT Core connectivity (MQTT)
- TimeStream connectivity
- External API calls (Stripe)

## Security

### IAM Roles

**ECS Task Execution Role:**
- Pull images from ECR
- Write logs to CloudWatch
- Read secrets from Secrets Manager

**ECS Task Role:**
- DynamoDB CRUD operations
- TimeStream write/query
- IoT provisioning operations
- Secrets Manager read

**Local Dev User:**
- Same permissions as ECS Task Role
- For local development against AWS dev

### Secrets Management

| Secret | Purpose |
|--------|---------|
| `{prefix}/processor/iot-certificate` | Processor MQTT credentials |
| `{prefix}/local-dev/iot-certificate` | Local dev MQTT credentials |
| `{prefix}/local-dev/credentials` | Local dev AWS credentials |
| `{prefix}/stripe-api-key` | Stripe secret key (future) |

### Network Security

**ALB Security Group:**
```
Inbound: 80, 443 from 0.0.0.0/0
Outbound: 8080 to Task SG
```

**Task Security Group:**
```
Inbound: 8080 from ALB SG
Outbound: 443 to 0.0.0.0/0 (AWS services)
```

## Monitoring

### CloudWatch Dashboard

Widgets:
- ECS CPU/Memory utilization
- ALB request count, latency, errors
- DynamoDB read/write capacity
- TimeStream ingestion metrics
- IoT Core message count

### Alarms

| Alarm | Threshold | Action |
|-------|-----------|--------|
| High CPU | >80% for 5 min | SNS notification |
| High Memory | >80% for 5 min | SNS notification |
| No Running Tasks | 0 tasks for 2 min | SNS notification |
| ALB 5xx Errors | >10 in 5 min | SNS notification |

### Logs

All logs go to CloudWatch Logs:

| Log Group | Source |
|-----------|--------|
| `/ecs/{prefix}-processor` | Fargate task logs |
| `/aws/iot/{prefix}` | IoT Core activity |

Log retention: 30 days (dev), 90 days (prod)

## Cost Considerations

### Dev Environment Estimate

| Service | Monthly Cost |
|---------|--------------|
| Fargate (1 task, 256 CPU, 512 MB) | ~$10 |
| NAT Gateway | ~$35 + data |
| DynamoDB (on-demand) | ~$5 |
| TimeStream | ~$10-20 |
| IoT Core | ~$1 per million messages |
| ALB | ~$16 + data |
| **Total** | **~$80-100/month** |

### Cost Optimization Tips

1. **NAT Gateway:** Consider NAT Instance for dev (~$4/month)
2. **Fargate Spot:** Use Spot for dev (up to 70% savings)
3. **TimeStream:** Adjust magnetic retention based on tier
4. **Reserved Capacity:** For prod, consider savings plans

### Scaling Considerations

| Load | Action |
|------|--------|
| More boats | IoT Core scales automatically |
| More queries | Add Fargate tasks |
| More storage | TimeStream/DynamoDB auto-scale |
| Global users | Multi-region deployment needed |

## Deployment Commands

```bash
# Initialize (first time)
cd terraform/environments/dev
terraform init

# Plan changes
terraform plan -out=tfplan

# Apply changes
terraform apply tfplan

# Destroy (careful!)
terraform destroy

# Deploy new application version
aws ecr get-login-password --region us-east-1 | \
  docker login --username AWS --password-stdin $ECR_URL

docker build -t signalk-cloud-processor ./signalk-bootstrap
docker tag signalk-cloud-processor:latest $ECR_URL:latest
docker push $ECR_URL:latest

aws ecs update-service \
  --cluster signalk-cloud-dev-cluster \
  --service signalk-cloud-dev-service \
  --force-new-deployment
```
