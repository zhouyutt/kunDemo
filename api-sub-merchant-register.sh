#!/usr/bin/env bash

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [ -f "./env.sh" ]; then
  # shellcheck disable=SC1091
  source "./env.sh"
else
  echo "env.sh not found. Please run: cp env.example.sh env.sh && edit your env.sh" >&2
  exit 1
fi

chmod +x ./mvnw

# 生成一个简单的 email / requestNo，避免重复
TS="$(date +%s)"
EMAIL="demo-${TS}@kun.test.com"
REQ_NO="REQ-${TS}"

BODY="{\"email\":\"${EMAIL}\",\"requestNo\":\"${REQ_NO}\"}"

echo "Calling /rest/v2.0/customer/register with:"
echo "  email      = ${EMAIL}"
echo "  requestNo  = ${REQ_NO}"

./mvnw -q exec:java -pl kun-api-demo -Dexec.args="POST /rest/v2.0/customer/register ${BODY}"

