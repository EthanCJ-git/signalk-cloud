#!/bin/bash

source .env

# Requires mosquitto-clients: brew install mosquitto
mosquitto_pub \
  --cafile "${LOCAL_DEV_CERTS_DIR}/AmazonRootCA1.pem" \
  --cert "${LOCAL_DEV_CERTS_DIR}/certificate.pem" \
  --key "${LOCAL_DEV_CERTS_DIR}/private-key.pem" \
  -h "${AWS_IOT_ENDPOINT}" \
  -p 8883 \
  -t "boats/test-boat-1/raw/navigation/position" \
  -m '{"path":"navigation.position","value":{"latitude":43.5,"longitude":-70.2},"timestamp":"2025-01-01T12:00:00Z","source":"gps"}'
