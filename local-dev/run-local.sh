#!/bin/bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(dirname "${SCRIPT_DIR}")"
ENV_FILE="${SCRIPT_DIR}/.env"

# Check if .env exists
if [ ! -f "${ENV_FILE}" ]; then
    echo "ERROR: .env file not found. Please run setup-local-env.sh first."
    exit 1
fi

# Load environment
set -a
source "${ENV_FILE}"
set +a

echo "=== Starting SignalK Cloud Locally ==="
echo "AWS Region: ${AWS_REGION}"
echo "IoT Endpoint: ${AWS_IOT_ENDPOINT}"
echo "Profile: ${SPRING_PROFILES_ACTIVE}"
echo ""

cd "${PROJECT_ROOT}"

# Run with Maven
./mvnw spring-boot:run -pl signalk-bootstrap \
    -Dspring-boot.run.jvmArguments="-Daws.region=${AWS_REGION}"
