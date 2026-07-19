#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CERTS_DIR="${SCRIPT_DIR}/certs"
ENV_FILE="${SCRIPT_DIR}/.env"

echo "=== SignalK Cloud Local Development Setup ==="
echo ""

# Check AWS CLI
if ! command -v aws &> /dev/null; then
    echo "ERROR: AWS CLI is not installed. Please install it first."
    exit 1
fi

# Check jq
if ! command -v jq &> /dev/null; then
    echo "ERROR: jq is not installed. Please install it first."
    exit 1
fi

# Get AWS region
AWS_REGION="${AWS_REGION:-us-east-1}"
echo "Using AWS region: ${AWS_REGION}"

# Get environment prefix
NAME_PREFIX="${NAME_PREFIX:-signalk-cloud-dev}"
echo "Using name prefix: ${NAME_PREFIX}"

# Create certs directory
mkdir -p "${CERTS_DIR}"

echo ""
echo "=== Fetching IoT Endpoint ==="
IOT_ENDPOINT=$(aws iot describe-endpoint --endpoint-type iot:Data-ATS --region "${AWS_REGION}" --query 'endpointAddress' --output text)
echo "IoT Endpoint: ${IOT_ENDPOINT}"

echo ""
echo "=== Downloading Amazon Root CA ==="
curl -s -o "${CERTS_DIR}/AmazonRootCA1.pem" https://www.amazontrust.com/repository/AmazonRootCA1.pem
echo "Downloaded: ${CERTS_DIR}/AmazonRootCA1.pem"

echo ""
echo "=== Fetching IoT Certificate from Secrets Manager ==="
SECRET_NAME="${NAME_PREFIX}/local-dev/iot-certificate"

SECRET_VALUE=$(aws secretsmanager get-secret-value \
    --secret-id "${SECRET_NAME}" \
    --region "${AWS_REGION}" \
    --query 'SecretString' \
    --output text)

echo "${SECRET_VALUE}" | jq -r '.certificate_pem' > "${CERTS_DIR}/certificate.pem"
echo "${SECRET_VALUE}" | jq -r '.private_key' > "${CERTS_DIR}/private-key.pem"

chmod 600 "${CERTS_DIR}/private-key.pem"
echo "Downloaded certificates to ${CERTS_DIR}/"

echo ""
echo "=== Fetching Cognito Configuration ==="
# Get Cognito User Pool ID (assumes only one matching pool)
USER_POOL_ID=$(aws cognito-idp list-user-pools --max-results 60 --region "${AWS_REGION}" \
    --query "UserPools[?Name=='${NAME_PREFIX}-users'].Id" --output text)

if [ -z "${USER_POOL_ID}" ]; then
    echo "WARNING: Could not find Cognito User Pool"
else
    echo "User Pool ID: ${USER_POOL_ID}"
    
    # Get Client ID
    CLIENT_ID=$(aws cognito-idp list-user-pool-clients --user-pool-id "${USER_POOL_ID}" --region "${AWS_REGION}" \
        --query "UserPoolClients[?ClientName=='${NAME_PREFIX}-web-client'].ClientId" --output text)
    echo "Client ID: ${CLIENT_ID}"
fi

# Get Identity Pool ID
IDENTITY_POOL_ID=$(aws cognito-identity list-identity-pools --max-results 60 --region "${AWS_REGION}" \
    --query "IdentityPools[?IdentityPoolName=='${NAME_PREFIX}-identity-pool'].IdentityPoolId" --output text)

if [ -z "${IDENTITY_POOL_ID}" ]; then
    echo "WARNING: Could not find Cognito Identity Pool"
else
    echo "Identity Pool ID: ${IDENTITY_POOL_ID}"
fi

echo ""
echo "=== Generating .env File ==="
cat > "${ENV_FILE}" << EOF
# SignalK Cloud Local Development Environment
# Generated on $(date)

# AWS Configuration
AWS_REGION=${AWS_REGION}
AWS_IOT_ENDPOINT=${IOT_ENDPOINT}

# Local certificate paths
LOCAL_DEV_CERTS_DIR=${CERTS_DIR}

# Cognito Configuration
COGNITO_USER_POOL_ID=${USER_POOL_ID}
COGNITO_CLIENT_ID=${CLIENT_ID}
COGNITO_IDENTITY_POOL_ID=${IDENTITY_POOL_ID}

# Spring Profile
SPRING_PROFILES_ACTIVE=local
EOF

echo "Generated: ${ENV_FILE}"

echo ""
echo "=== Verifying AWS Credentials ==="
IDENTITY=$(aws sts get-caller-identity --query 'Arn' --output text)
echo "Authenticated as: ${IDENTITY}"

echo ""
echo "=== Setup Complete ==="
echo ""
echo "To run the application locally:"
echo ""
echo "  1. Source the environment file:"
echo "     source ${ENV_FILE}"
echo ""
echo "  2. Run the Spring Boot application:"
echo "     cd $(dirname "${SCRIPT_DIR}")"
echo "     ./mvnw spring-boot:run -pl signalk-bootstrap"
echo ""
echo "  Or use the provided run script:"
echo "     ${SCRIPT_DIR}/run-local.sh"
echo ""
