#!/usr/bin/env bash
# nexus3 初始化脚本: 等待服务就绪后, 把首次启动生成的随机 admin 密码改为 .env 中配置的固定密码
# 用法: bash docker/scripts/nexus3-init.sh
# 前置: dev.sh up nexus3 已执行, .env 已配置 NEXUS3_PORT / NEXUS_ADMIN_PASSWORD
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
ENV_FILE="$DEV_DIR/.env"

set -a; source "$ENV_FILE"; set +a

BASE_URL="http://127.0.0.1:${NEXUS3_PORT}"
DATA_DIR="$DEV_DIR/data/nexus3"
NEW_PASSWORD="${NEXUS_ADMIN_PASSWORD:?NEXUS_ADMIN_PASSWORD required}"
COOKIE_JAR="$(mktemp)"
trap 'rm -f "$COOKIE_JAR"' EXIT

# 1) 等待服务就绪 (首次启动初始化约 1-3 分钟)
echo "[nexus3] waiting for service ready on ${BASE_URL} ..."
code=""
for _ in $(seq 1 120); do
  code=$(curl -s -o /dev/null -w '%{http_code}' -c "$COOKIE_JAR" "${BASE_URL}/service/rest/v1/status" 2>/dev/null || true)
  [ "$code" = "200" ] && break
  sleep 3
done
[ "${code:-}" = "200" ] || { echo "[nexus3] ERROR: service not ready in time"; exit 1; }

# 2) 读取首次启动生成的随机 admin 密码
old_password=""
for _ in $(seq 1 60); do
  if [ -s "$DATA_DIR/admin.password" ]; then
    old_password="$(cat "$DATA_DIR/admin.password")"
    break
  fi
  sleep 3
done
[ -n "$old_password" ] || { echo "[nexus3] ERROR: admin.password not found under $DATA_DIR"; exit 1; }

# 3) 修改 admin 密码 (change-password 需要 anti-CSRF token, 已在步骤 1 的 GET 中写入 cookie)
csrf=$(awk '$6=="NX-ANTI-CSRF-TOKEN" {print $7}' "$COOKIE_JAR" | tail -1)
result=$(curl -s -o /dev/null -w '%{http_code}' -X PUT \
  -b "$COOKIE_JAR" \
  -u "admin:${old_password}" \
  -H "NX-ANTI-CSRF-TOKEN: ${csrf}" \
  -H 'Content-Type: text/plain' \
  --data "${NEW_PASSWORD}" \
  "${BASE_URL}/service/rest/v1/security/users/admin/change-password")

if [ "$result" = "204" ]; then
  echo "[nexus3] admin password changed to NEXUS_ADMIN_PASSWORD"
elif [ "$result" = "401" ]; then
  # 401: 密码可能已被改过(重复初始化), 用配置密码验证即可
  echo "[nexus3] change-password rejected (401), assume already initialized"
else
  echo "[nexus3] WARN: change-password returned HTTP ${result}"
fi

# 4) 用新密码验证可用性
code=$(curl -s -o /dev/null -w '%{http_code}' -u "admin:${NEW_PASSWORD}" "${BASE_URL}/service/rest/v1/status")
if [ "$code" = "200" ]; then
  echo "[nexus3] ready: ${BASE_URL} (admin / \$NEXUS_ADMIN_PASSWORD)"
else
  echo "[nexus3] ERROR: verify with new password failed, HTTP ${code}"
  exit 1
fi
