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

# 生成一个简单的 requestNo，避免重复
TS="$(date +%s)"
REQ_NO="BAL-${TS}"

# 数字货币账户：USDT + DIGITAL
BODY="{\"requestNo\":\"${REQ_NO}\",\"currency\":\"USDT\",\"currencyType\":\"DIGITAL\"}"

echo "Calling /rest/v2.0/trade/account/outAccount/query with:"
echo "  requestNo    = ${REQ_NO}"
echo "  currency     = USDT"
echo "  currencyType = DIGITAL"

./mvnw -q exec:java -pl kun-api-demo -Dexec.args="POST /rest/v2.0/trade/account/outAccount/query ${BODY}"

