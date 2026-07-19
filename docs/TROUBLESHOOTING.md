# Troubleshooting Guide

This document covers common issues and their solutions.

## Table of Contents

1. [Local Development Issues](#local-development-issues)
2. [MQTT / IoT Core Issues](#mqtt--iot-core-issues)
3. [Database Issues](#database-issues)
4. [Authentication Issues](#authentication-issues)
5. [Deployment Issues](#deployment-issues)

---

## Local Development Issues

### Setup Script Fails

**Symptom:** `setup-local-env.sh` fails with an error.

**Check AWS credentials:**
```bash
aws sts get-caller-identity
```

**Check jq is installed:**
```bash
jq --version
# Install: brew install jq (macOS) or apt install jq (Linux)
```

**Check Secrets Manager access:**
```bash
aws secretsmanager list-secrets --query 'SecretList[*].Name'
```

**Solution:** Ensure you have AWS credentials configured with access to the dev environment. The setup script needs to read secrets from Secrets Manager.

---

### Application Won't Start

**Symptom:** Spring Boot fails to start locally.

**Check environment variables:**
```bash
source local-dev/.env
env | grep AWS
env | grep COGNITO
```

**Common causes:**

1. **Missing .env file:**
   ```bash
   cd local-dev
   ./setup-local-env.sh
   ```

2. **Wrong profile:**
   ```bash
   export SPRING_PROFILES_ACTIVE=local
   ```

3. **Certificate files missing:**
   ```bash
   ls -la local-dev/certs/
   # Should contain: AmazonRootCA1.pem, certificate.pem, private-key.pem
   ```

4. **Port already in use:**
   ```bash
   lsof -i :8080
   # Kill the process or use a different port:
   ./mvnw spring-boot:run -pl signalk-bootstrap -Dserver.port=8081
   ```

---

### Build Fails

**Symptom:** Maven build fails.

**Check Java version:**
```bash
java -version
# Should be 21+
```

**Clear Maven cache:**
```bash
./mvnw clean
rm -rf ~/.m2/repository/com/myboat
./mvnw install
```

**Check for circular dependencies:**
```bash
./mvnw dependency:analyze -pl signalk-domain
```

---

## MQTT / IoT Core Issues

### Cannot Connect to IoT Core

**Symptom:** MQTT connection fails with timeout or certificate error.

**Check certificate validity:**
```bash
openssl x509 -in local-dev/certs/certificate.pem -text -noout | grep -A2 "Validity"
```

**Check IoT endpoint:**
```bash
aws iot describe-endpoint --endpoint-type iot:Data-ATS
```

**Test connection with mosquitto:**
```bash
source local-dev/.env
mosquitto_pub \
  --cafile local-dev/certs/AmazonRootCA1.pem \
  --cert local-dev/certs/certificate.pem \
  --key local-dev/certs/private-key.pem \
  -h $AWS_IOT_ENDPOINT \
  -p 8883 \
  -t "test/connection" \
  -m "hello" \
  -d
```

**Common causes:**

1. **Certificate not active:**
   ```bash
   # Check certificate status in AWS Console:
   # IoT Core → Security → Certificates
   # Should show "Active"
   ```

2. **Policy not attached:**
   ```bash
   # Check attached policies
   CERT_ARN=$(aws secretsmanager get-secret-value \
     --secret-id signalk-cloud-dev/local-dev/iot-certificate \
     --query 'SecretString' --output text | jq -r '.certificate_arn')
   
   aws iot list-attached-policies --target $CERT_ARN
   ```

3. **Firewall blocking port 8883:**
   ```bash
   # Test connectivity
   nc -zv $AWS_IOT_ENDPOINT 8883
   ```

---

### Messages Not Being Received

**Symptom:** Application connects but doesn't receive boat messages.

**Check subscription topics:**
```bash
# In AWS Console: IoT Core → Test → MQTT test client
# Subscribe to: boats/+/raw/#
# Verify messages are arriving
```

**Check processor policy allows subscription:**
```bash
aws iot get-policy --policy-name signalk-cloud-dev-local-processor-policy
```

**Verify topic filter:**
- Correct: `boats/+/raw/#`
- Wrong: `boats/*/raw/*` (different wildcard syntax)

---

### Messages Not Being Published

**Symptom:** Processed data not appearing on live topics.

**Check outbound topic pattern:**
- Input: `boats/{boatId}/raw/{path}`
- Output: `boats/{boatId}/live/{path}`

**Check policy allows publish:**
```bash
# Policy should include:
# "Action": "iot:Publish"
# "Resource": "arn:aws:iot:*:*:topic/boats/*/live/*"
```

---

## Database Issues

### DynamoDB Access Denied

**Symptom:** `AccessDeniedException` when accessing DynamoDB.

**Check IAM permissions:**
```bash
# Test with AWS CLI
aws dynamodb scan --table-name signalk-cloud-dev-boats --max-items 1
```

**Check table names in config:**
```yaml
# application-local.yml
aws:
  dynamodb:
    organizations-table: signalk-cloud-dev-organizations
    boats-table: signalk-cloud-dev-boats
```

**Check region:**
```bash
# Ensure region matches
aws dynamodb list-tables --region us-east-1
```

---

### DynamoDB Item Not Found

**Symptom:** Query returns null when item should exist.

**Check key format:**
```bash
# Keys are prefixed (e.g., "boat_" + UUID)
aws dynamodb get-item \
  --table-name signalk-cloud-dev-boats \
  --key '{"boatId": {"S": "boat_550e8400-e29b-41d4-a716-446655440000"}}'
```

**Check GSI being used:**
```bash
# If querying by tenantId, use TenantIndex
aws dynamodb query \
  --table-name signalk-cloud-dev-boats \
  --index-name TenantIndex \
  --key-condition-expression "tenantId = :tid" \
  --expression-attribute-values '{":tid": {"S": "org_123"}}'
```

---

### TimeStream Query Fails

**Symptom:** TimeStream query returns error or empty results.

**Check database/table names:**
```bash
aws timestream-query query \
  --query-string "SHOW DATABASES"

aws timestream-query query \
  --query-string "SHOW TABLES FROM signalk_cloud_dev_boatdata"
```

**Check data exists:**
```bash
aws timestream-query query \
  --query-string "SELECT * FROM signalk_cloud_dev_boatdata.sensors LIMIT 5"
```

**Check time range:**
```sql
-- TimeStream uses ISO timestamps
SELECT * FROM db.table
WHERE time BETWEEN ago(1h) AND now()
-- Not: WHERE timestamp > '2024-01-15'
```

**Check dimension names:**
```sql
-- Dimensions are case-sensitive
SELECT * FROM db.table WHERE boat_id = 'boat_123'
-- Not: WHERE boatId = 'boat_123'
```

---

### Data Not Appearing in TimeStream

**Symptom:** Writes succeed but data not queryable.

**Check buffer flush:**
- Data is buffered (100 records or 5 seconds)
- Force flush by stopping the application gracefully

**Check memory store duration:**
- Recent data is in memory store (default: 24 hours)
- Older data is in magnetic store

**Query with correct time measure:**
```sql
SELECT * FROM db.table
WHERE time > ago(1h)
ORDER BY time DESC
```

---

## Authentication Issues

### JWT Token Invalid

**Symptom:** API returns 401 Unauthorized.

**Check token expiration:**
```bash
# Decode JWT (don't paste sensitive tokens in online decoders!)
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.exp'
# Compare to current timestamp
date +%s
```

**Check token issuer:**
```bash
echo $TOKEN | cut -d'.' -f2 | base64 -d | jq '.iss'
# Should match Cognito User Pool URL
```

**Refresh token:**
```javascript
// In frontend
const session = await Auth.currentSession();
const token = session.getIdToken().getJwtToken();
```

---

### Cognito User Not Found

**Symptom:** Login fails with "User does not exist."

**Check user exists:**
```bash
aws cognito-idp admin-get-user \
  --user-pool-id $COGNITO_USER_POOL_ID \
  --username user@example.com
```

**Create test user:**
```bash
aws cognito-idp admin-create-user \
  --user-pool-id $COGNITO_USER_POOL_ID \
  --username test@example.com \
  --temporary-password "TempPass123!" \
  --user-attributes Name=email,Value=test@example.com
```

---

### Missing tenant_id Claim

**Symptom:** API returns 403 or tenant-related error.

**Check custom attribute:**
```bash
aws cognito-idp admin-get-user \
  --user-pool-id $COGNITO_USER_POOL_ID \
  --username user@example.com \
  --query 'UserAttributes[?Name==`custom:tenant_id`]'
```

**Set tenant_id:**
```bash
aws cognito-idp admin-update-user-attributes \
  --user-pool-id $COGNITO_USER_POOL_ID \
  --username user@example.com \
  --user-attributes Name=custom:tenant_id,Value=org_123
```

---

## Deployment Issues

### ECS Task Won't Start

**Symptom:** Service shows 0 running tasks.

**Check stopped task reason:**
```bash
CLUSTER=signalk-cloud-dev-cluster
TASKS=$(aws ecs list-tasks --cluster $CLUSTER --desired-status STOPPED --query 'taskArns[0]' --output text)
aws ecs describe-tasks --cluster $CLUSTER --tasks $TASKS \
  --query 'tasks[0].{reason:stoppedReason,code:stopCode}'
```

**Common reasons:**

1. **Image not found:**
   - Check ECR image exists
   - Check task definition image URI

2. **Health check failed:**
   - Check `/actuator/health` endpoint works
   - Increase health check grace period

3. **Resource limits:**
   - Increase CPU/memory in task definition

4. **Secrets access:**
   - Check execution role has Secrets Manager access

---

### Health Check Failing

**Symptom:** Tasks start but fail health check and restart.

**Check health endpoint locally:**
```bash
curl http://localhost:8080/actuator/health
```

**Check startup time:**
- Spring Boot may need more time to start
- Increase `healthCheckGracePeriodSeconds`

**Check dependencies:**
- Health check may fail if DynamoDB/TimeStream unreachable
- Check VPC endpoints and security groups

---

### ALB Returns 502/503

**Symptom:** Load balancer returns bad gateway errors.

**Check target group health:**
```bash
aws elbv2 describe-target-health \
  --target-group-arn TARGET_GROUP_ARN
```

**Common causes:**

1. **No healthy targets:**
   - Tasks not running or failing health checks

2. **Security group blocks traffic:**
   - ALB SG must allow outbound to task SG
   - Task SG must allow inbound from ALB SG

3. **Wrong port:**
   - Container port must match target group port (8080)

---

### Terraform Apply Fails

**Symptom:** Terraform errors during apply.

**State lock error:**
```bash
# Check for stuck lock
aws dynamodb get-item \
  --table-name terraform-locks \
  --key '{"LockID": {"S": "signalk-cloud-terraform-state/signalk-cloud/dev/terraform.tfstate"}}'

# Force unlock (dangerous!)
terraform force-unlock LOCK_ID
```

**Resource already exists:**
```bash
# Import existing resource
terraform import aws_iot_thing.boat signalk-cloud-dev-boat-123
```

**Quota exceeded:**
- Check AWS service quotas
- Request quota increase if needed

---

## Getting Help

If you can't resolve an issue:

1. **Check logs:**
   ```bash
   aws logs tail /ecs/signalk-cloud-dev-processor --follow
   ```

2. **Search existing issues:** Check the issue tracker

3. **Collect information:**
   - Error message (full stack trace)
   - Steps to reproduce
   - Environment (local/dev/prod)
   - Recent changes

4. **Ask for help:** Create an issue or reach out to the team
