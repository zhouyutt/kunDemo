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

# 公司相关参数有唯一校验，用时间戳做后缀；requestNo 每次唯一
SUFFIX="$(date +%s)"
REQUEST_NO="AUTH-${SUFFIX}"

PAYLOAD_FILE="${SCRIPT_DIR}/payloads/sub-merchant-register-body.json"
if [ ! -f "$PAYLOAD_FILE" ]; then
  echo "Payload file not found: $PAYLOAD_FILE" >&2
  exit 1
fi

# 替换占位符（phone 用 4 位后缀），写入项目目录便于排查
PHONE_SUFFIX="${SUFFIX: -4}"
BODY_FILE="${SCRIPT_DIR}/payloads/.body-register-${SUFFIX}.json"
sed "s/{{REQUEST_NO}}/${REQUEST_NO}/g; s/{{SUFFIX}}/${SUFFIX}/g; s/{{PHONE_SUFFIX}}/${PHONE_SUFFIX}/g" "$PAYLOAD_FILE" > "$BODY_FILE"

echo "Calling /rest/v2.0/customer/subMerchant/register (子商户入网认证)"
echo "  requestNo = ${REQUEST_NO}"
echo "  body file = ${BODY_FILE}"

# 通过环境变量传 body 文件路径（绝对路径）
export KUN_BODY_FILE="${BODY_FILE}"
./mvnw -q exec:java -pl kun-api-demo -Dexec.args="POST /rest/v2.0/customer/subMerchant/register"
unset KUN_BODY_FILE

# 可选：跑完后删除 body 文件；若需排查可注释掉下一行
# rm -f "$BODY_FILE"
