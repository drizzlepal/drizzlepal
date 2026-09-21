#!/usr/bin/env bash
# 在 Nexus 中创建 docker-hosted 镜像仓库（幂等）
# 依赖: docker/developments/.env 中的 NEXUS3_PORT / NEXUS3_DOCKER_PORT
# 密码来源(按顺序): 环境变量 NEXUS_ADMIN_PASSWORD -> backend/settings/settings.xml 的 maven-common server
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
ENV_FILE="$DEV_DIR/.env"

set -a; source "$ENV_FILE"; set +a

NEXUS_PORT="${NEXUS3_PORT:-18081}"
DOCKER_PORT="${NEXUS3_DOCKER_PORT:-18082}"
NEXUS_USER="${NEXUS_ADMIN:-admin}"
NEXUS_PASS="${NEXUS_ADMIN_PASSWORD:-}"

# 兜底：从 backend 的 settings.xml 取 maven-common 的密码（backend 与本仓库同级）
if [ -z "$NEXUS_PASS" ]; then
  BF="${BACKEND_SETTINGS:-$(cd "$SCRIPT_DIR/../../.." && pwd)/backend/settings/settings.xml}"
  [ -f "$BF" ] && NEXUS_PASS=$(awk '/<id>maven-common<\/id>/{f=1} f&&/<password>/{print; exit}' "$BF" | sed -E 's/.*<password>(.*)<\/password>.*/\1/')
fi
[ -n "$NEXUS_PASS" ] || { echo "错误: 未能获取 Nexus 管理员密码，请设置 NEXUS_ADMIN_PASSWORD 或保证 backend/settings/settings.xml 含 maven-common server"; exit 1; }

CRED=$(printf '%s:%s' "$NEXUS_USER" "$NEXUS_PASS" | base64 -w0)
API="http://localhost:${NEXUS_PORT}/service/rest/v1/repositories"

echo "检查 docker-hosted 是否已存在..."
if curl -s -H "Authorization: Basic $CRED" "$API" | grep -q '"name" : "docker-hosted"'; then
  echo "docker-hosted 已存在，跳过创建"
else
  echo "创建 docker-hosted (httpPort=${DOCKER_PORT})..."
  curl -s -H "Authorization: Basic $CRED" -H "Content-Type: application/json" \
    -X POST "$API/docker/hosted" \
    -d "{\"name\":\"docker-hosted\",\"online\":true,\"storage\":{\"blobStoreName\":\"default\",\"strictContentTypeValidation\":true,\"writePolicy\":\"ALLOW\"},\"docker\":{\"httpPort\":${DOCKER_PORT},\"httpsPort\":null,\"forceBasicAuth\":true,\"v1Enabled\":false}}" \
    -w "\nHTTP %{http_code}\n"
fi

echo "完成。镜像仓库地址: localhost:${DOCKER_PORT}"
echo "登录示例: docker login -u ${NEXUS_USER} localhost:${DOCKER_PORT}"
echo "推送示例: docker tag <img> localhost:${DOCKER_PORT}/drizzlepal/<svc>:<revision> && docker push localhost:${DOCKER_PORT}/drizzlepal/<svc>:<revision>"
