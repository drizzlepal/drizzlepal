#!/bin/bash
# 将 backend/config/nacos/*.yaml upsert（存在即覆盖）到 Nacos 配置中心，幂等可重复执行。
# 用法:
#   ./backend/scripts/nacos-import.sh                        # 默认 127.0.0.1:18840
#   NACOS_SERVER_ADDRS=10.0.0.5:18840 ./backend/scripts/nacos-import.sh
# 环境变量:
#   NACOS_SERVER_ADDRS   Nacos 地址（host:port），默认 127.0.0.1:18840
#   NACOS_NAMESPACE      命名空间（空 = public）
#   NACOS_GROUP          分组，默认 DEFAULT_GROUP
#   NACOS_USERNAME/NACOS_PASSWORD  开启鉴权的 Nacos 需提供（自动 login 换 accessToken）
set -euo pipefail

SERVER="${NACOS_SERVER_ADDRS:-127.0.0.1:18840}"
GROUP="${NACOS_GROUP:-DEFAULT_GROUP}"
TENANT="${NACOS_NAMESPACE:-}"
DIR="$(cd "$(dirname "$0")/../config/nacos" && pwd)"

AUTH_PARAMS=()
if [[ -n "${NACOS_USERNAME:-}" && -n "${NACOS_PASSWORD:-}" ]]; then
  TOKEN=$(curl -s -X POST "http://${SERVER}/nacos/v1/auth/login" \
    -d "username=${NACOS_USERNAME}&password=${NACOS_PASSWORD}" \
    | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')
  AUTH_PARAMS=(-d "accessToken=${TOKEN}")
fi

count=0
for file in "${DIR}"/*.yaml; do
  dataId=$(basename "$file")
  status=$(curl -s -o /dev/null -w "%{http_code}" --max-time 10 -X POST "http://${SERVER}/nacos/v1/cs/configs" \
    -d "dataId=${dataId}" \
    -d "group=${GROUP}" \
    -d "tenant=${TENANT}" \
    -d "type=yaml" \
    --data-urlencode "content@${file}" \
    "${AUTH_PARAMS[@]}" || true)
  if [[ "$status" == "200" ]]; then
    echo "  ✓ ${dataId}"
    count=$((count + 1))
  else
    echo "  ✗ ${dataId} (HTTP ${status:-连接失败})" >&2
    echo "    请确认 Nacos 已启动: bash infrastructure/docker/scripts/dev.sh up nacos-without-auth" >&2
    exit 1
  fi
done

echo "已 upsert ${count} 个配置到 Nacos ${SERVER} (group=${GROUP}, namespace='${TENANT}')"
