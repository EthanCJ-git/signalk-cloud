# Deployment Guide

This document covers deployment procedures for SignalK Cloud.

## Table of Contents

1. [Environments](#environments)
2. [Prerequisites](#prerequisites)
3. [Infrastructure Deployment](#infrastructure-deployment)
4. [Application Deployment](#application-deployment)
5. [Rollback Procedures](#rollback-procedures)
6. [Monitoring Deployments](#monitoring-deployments)

## Environments

| Environment | Purpose | URL |
|-------------|---------|-----|
| Local | Development | http://localhost:8080 |
| Dev | Integration testing | https://api.dev.signalk-cloud.com |
| Prod | Production | https://api.signalk-cloud.com |

### Environment Differences

| Setting | Dev | Prod |
|---------|-----|------|
| Fargate CPU | 256 | 512 |
| Fargate Memory | 512 MB | 1024 MB |
| Task Count | 1 | 2+ |
| TimeStream Retention | 90 days | 365 days |
| Log Retention | 30 days | 90 days |
| Alerting | Email only | Email + PagerDuty |

## Prerequisites

### AWS Access

```bash
# Configure profiles
aws configure --profile signalk-dev
aws configure --profile signalk-prod

# Verify access
aws sts get-caller-identity --profile signalk-dev
aws sts get-caller-identity --profile signalk-prod
```

### Terraform State

Ensure state backend exists (one-time setup):

```bash
# Create S3 bucket for state
aws s3 mb s3://signalk-cloud-terraform-state --region us-east-1

# Enable versioning
aws s3api put-bucket-versioning \
  --bucket signalk-cloud-terraform-state \
  --versioning-configuration Status=Enabled

# Create DynamoDB table for locks
aws dynamodb create-table \
  --table-name terraform-locks \
  --attribute-definitions AttributeName=LockID,AttributeType=S \
  --key-schema AttributeName=LockID,KeyType=HASH \
  --billing-mode PAY_PER_REQUEST
```

### Docker Registry Access

```bash
# Login to ECR
aws ecr get-login-password --region us-east-1 | \
  docker login --username AWS --password-stdin \
  $(aws sts get-caller-identity --query Account --output text).dkr.ecr.us-east-1.amazonaws.com
```

## Infrastructure Deployment

### First-Time Setup

```bash
cd terraform/environments/dev  # or prod

# Initialize Terraform
terraform init

# Review plan
terraform plan -out=tfplan

# Apply infrastructure
terraform apply tfplan
```

### Updating Infrastructure

```bash
cd terraform/environments/dev

# Pull latest changes
git pull

# Plan changes
terraform plan -out=tfplan

# Review the plan carefully!
# Look for:
# - Resources being destroyed
# - Security group changes
# - IAM policy changes

# Apply if approved
terraform apply tfplan
```

### Terraform Outputs

After applying, note important outputs:

```bash
terraform output

# Key outputs:
# - ecr_repository_url
# - ecs_cluster_name
# - ecs_service_name
# - alb_dns_name
# - iot_endpoint
# - cognito_user_pool_id
```

## Application Deployment

### Build Application

```bash
# Clean build
./mvnw clean package -DskipTests

# Run tests
./mvnw test

# Build with tests
./mvnw clean package
```

### Build Docker Image

```bash
# Build image
docker build -t signalk-cloud-processor ./signalk-bootstrap

# Test locally (optional)
docker run -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=local \
  -e AWS_REGION=us-east-1 \
  signalk-cloud-processor
```

### Push to ECR

```bash
# Get ECR URL from Terraform output
ECR_URL=$(cd terraform/environments/dev && terraform output -raw ecr_repository_url)

# Tag image
docker tag signalk-cloud-processor:latest $ECR_URL:latest
docker tag signalk-cloud-processor:latest $ECR_URL:$(git rev-parse --short HEAD)

# Push
docker push $ECR_URL:latest
docker push $ECR_URL:$(git rev-parse --short HEAD)
```

### Deploy to ECS

```bash
# Get cluster and service names
CLUSTER=$(cd terraform/environments/dev && terraform output -raw ecs_cluster_name)
SERVICE=$(cd terraform/environments/dev && terraform output -raw ecs_service_name)

# Force new deployment
aws ecs update-service \
  --cluster $CLUSTER \
  --service $SERVICE \
  --force-new-deployment

# Wait for deployment to complete
aws ecs wait services-stable \
  --cluster $CLUSTER \
  --services $SERVICE
```

### Deployment Script

For convenience, use this script:

```bash
#!/bin/bash
# deploy.sh

set -e

ENV=${1:-dev}
echo "Deploying to $ENV environment"

# Build
echo "Building application..."
./mvnw clean package -DskipTests

# Get outputs
cd terraform/environments/$ENV
ECR_URL=$(terraform output -raw ecr_repository_url)
CLUSTER=$(terraform output -raw ecs_cluster_name)
SERVICE=$(terraform output -raw ecs_service_name)
cd ../../..

# Build and push image
echo "Building Docker image..."
docker build -t signalk-cloud-processor ./signalk-bootstrap

echo "Pushing to ECR..."
aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin $ECR_URL

GIT_SHA=$(git rev-parse --short HEAD)
docker tag signalk-cloud-processor:latest $ECR_URL:latest
docker tag signalk-cloud-processor:latest $ECR_URL:$GIT_SHA
docker push $ECR_URL:latest
docker push $ECR_URL:$GIT_SHA

# Deploy
echo "Deploying to ECS..."
aws ecs update-service \
  --cluster $CLUSTER \
  --service $SERVICE \
  --force-new-deployment

echo "Waiting for deployment to stabilize..."
aws ecs wait services-stable \
  --cluster $CLUSTER \
  --services $SERVICE

echo "Deployment complete!"
```

Usage:

```bash
chmod +x deploy.sh
./deploy.sh dev   # Deploy to dev
./deploy.sh prod  # Deploy to prod
```

### Blue-Green Deployment

For zero-downtime production deployments:

1. **ECS handles this automatically** with the default rolling update strategy
2. New tasks start before old tasks stop
3. ALB health checks verify new tasks are healthy

Configuration in Terraform:

```hcl
deployment_configuration {
  maximum_percent         = 200  # Allow 2x tasks during deployment
  minimum_healthy_percent = 100  # Keep all old tasks until new ones healthy
}
```

## Rollback Procedures

### Quick Rollback (Revert to Previous Image)

```bash
# List recent images
aws ecr describe-images \
  --repository-name signalk-cloud-dev-processor \
  --query 'sort_by(imageDetails,&imagePushedAt)[-5:].imageTags' \
  --output table

# Update task definition to use previous image tag
# Then force new deployment
aws ecs update-service \
  --cluster $CLUSTER \
  --service $SERVICE \
  --task-definition signalk-cloud-dev-processor:PREVIOUS_REVISION \
  --force-new-deployment
```

### Rollback Infrastructure

```bash
# Terraform maintains state history
cd terraform/environments/dev

# Show current state
terraform show

# If needed, restore from S3 version
aws s3api list-object-versions \
  --bucket signalk-cloud-terraform-state \
  --prefix signalk-cloud/dev/terraform.tfstate

# Download previous version
aws s3api get-object \
  --bucket signalk-cloud-terraform-state \
  --key signalk-cloud/dev/terraform.tfstate \
  --version-id VERSION_ID \
  terraform.tfstate.backup

# Carefully plan and apply
terraform plan
terraform apply
```

### Database Rollback

**DynamoDB:**
- Point-in-time recovery enabled
- Can restore to any point in last 35 days

```bash
aws dynamodb restore-table-to-point-in-time \
  --source-table-name signalk-cloud-dev-boats \
  --target-table-name signalk-cloud-dev-boats-restored \
  --restore-date-time 2024-01-15T10:00:00Z
```

**TimeStream:**
- Data is append-only
- Cannot rollback, but can query historical data
- If needed, filter by timestamp in application

## Monitoring Deployments

### Watch Deployment Progress

```bash
# Watch service events
watch -n 5 "aws ecs describe-services \
  --cluster $CLUSTER \
  --services $SERVICE \
  --query 'services[0].events[:5]'"
```

### Check Task Status

```bash
# List running tasks
aws ecs list-tasks --cluster $CLUSTER --service-name $SERVICE

# Describe task
aws ecs describe-tasks \
  --cluster $CLUSTER \
  --tasks TASK_ARN \
  --query 'tasks[0].{status:lastStatus,health:healthStatus}'
```

### View Logs

```bash
# Get log group
LOG_GROUP="/ecs/signalk-cloud-dev-processor"

# Tail logs
aws logs tail $LOG_GROUP --follow

# Search for errors
aws logs filter-log-events \
  --log-group-name $LOG_GROUP \
  --filter-pattern "ERROR" \
  --start-time $(date -d '1 hour ago' +%s000)
```

### Health Checks

```bash
# ALB health
ALB_DNS=$(terraform output -raw alb_dns_name)
curl -s https://$ALB_DNS/actuator/health | jq .

# Expected:
# {
#   "status": "UP",
#   "components": {
#     "dynamodb": {"status": "UP"},
#     "timestream": {"status": "UP"},
#     "mqtt": {"status": "UP"}
#   }
# }
```

### CloudWatch Dashboard

Access the pre-configured dashboard:

1. Open AWS Console → CloudWatch → Dashboards
2. Select `signalk-cloud-dev-dashboard`
3. Review:
   - ECS CPU/Memory
   - ALB Request Count
   - ALB Latency (p50, p95, p99)
   - Error rates

### Alerts

Configured alerts send to SNS:

| Alert | Condition | Action |
|-------|-----------|--------|
| High CPU | >80% for 5 min | Email notification |
| High Memory | >80% for 5 min | Email notification |
| No Tasks | 0 running tasks | Email notification |
| High Error Rate | >10 5xx in 5 min | Email notification |

Subscribe to alerts:

```bash
aws sns subscribe \
  --topic-arn arn:aws:sns:us-east-1:ACCOUNT:signalk-cloud-dev-alerts \
  --protocol email \
  --notification-endpoint your-email@example.com
```

## Production Deployment Checklist

Before deploying to production:

- [ ] All tests pass (`./mvnw test`)
- [ ] Code reviewed and approved
- [ ] Tested in dev environment
- [ ] Database migrations tested (if any)
- [ ] Rollback plan documented
- [ ] Team notified of deployment window
- [ ] Monitoring dashboard open
- [ ] On-call engineer available

After deployment:

- [ ] Health check passes
- [ ] Smoke tests pass
- [ ] No error spike in logs
- [ ] Metrics look normal
- [ ] Document deployment in changelog

## Troubleshooting

### Task Won't Start

```bash
# Check stopped tasks
aws ecs list-tasks --cluster $CLUSTER --desired-status STOPPED

# Describe for stop reason
aws ecs describe-tasks --cluster $CLUSTER --tasks TASK_ARN \
  --query 'tasks[0].{reason:stoppedReason,code:stopCode}'
```

Common issues:
- Image not found → Check ECR push succeeded
- Health check failed → Check application logs
- Memory exceeded → Increase task memory
- IAM error → Check task role permissions

### Connection Issues

```bash
# Test IoT Core connectivity
mosquitto_pub --cafile AmazonRootCA1.pem \
  --cert certificate.pem \
  --key private-key.pem \
  -h $IOT_ENDPOINT -p 8883 \
  -t "test" -m "hello"

# Test DynamoDB connectivity
aws dynamodb describe-table --table-name signalk-cloud-dev-boats

# Test TimeStream connectivity
aws timestream-query query \
  --query-string "SELECT 1"
```

### Performance Issues

1. Check CloudWatch metrics for bottlenecks
2. Review TimeStream query patterns
3. Check DynamoDB consumed capacity
4. Consider scaling ECS tasks
