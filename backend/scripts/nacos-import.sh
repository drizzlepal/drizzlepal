#!/bin/bash
# 将 backend/config/nacos/*.yaml upsert（存在即覆盖）到 Nacos 配置中心，幂等可重复执行。
# 自动完成 Nacos 3.x 首次鉴权初始化（admin 密码）、命名空间创建、配置导入。
# 用法:
#   # developments（Nacos 3.1 集群，默认 18948/18951/18954）
#   set -a && source backend/.env && set +a && ./backend/scripts/nacos-import.sh
#   # deploy（Nacos 3.1 集群，58958/58968/58978）
#   set -a && source backend/.env.prod && set +a && ./backend/scripts/nacos-import.sh
#   # 也可显式指定
#   NACOS_SERVER_ADDRS=127.0.0.1:58958 NACOS_NAMESPACE=drizzlepal ./backend/scripts/nacos-import.sh
# 环境变量:
#   NACOS_SERVER_ADDRS  Nacos 地址（host:port，逗号分隔取第一个），默认 127.0.0.1:18948
#   NACOS_NAMESPACE     命名空间（空 = public），不存在时自动创建
#   NACOS_GROUP         分组，默认 drizzlepal
#   NACOS_USERNAME/NACOS_PASSWORD  开启鉴权的 Nacos 需提供（首次自动初始化 admin，随后 login 换 accessToken）
set -euo pipefail

SERVER="${NACOS_SERVER_ADDRS:-127.0.0.1:18948,127.0.0.1:18951,127.0.0.1:18954}"
SERVER="${SERVER%%,*}"
SERVER="${SERVER#http://}"
SERVER="${SERVER%%/*}"
BASE="http://${SERVER}"
GROUP="${NACOS_GROUP:-drizzlepal}"
TENANT="${NACOS_NAMESPACE:-public}"
DIR="$(cd "$(dirname "$0")/../config/nacos" && pwd)"

json_code() {
  sed -n 's/.*"code":\([0-9-]*\).*/\1/p' | head -n 1
}

AUTH_ARGS=()
TOKEN=""
if [[ -n "${NACOS_USERNAME:-}" && -n "${NACOS_PASSWORD:-}" ]]; then
  # 首次开启鉴权后 Nacos 3.x 要求初始化管理员密码；已初始化时返回 code=409，可忽略
  INIT_RESP=$(curl -s --max-time 10 -X POST "${BASE}/nacos/v3/auth/user/admin" \
    --data-urlencode "password=${NACOS_PASSWORD}" || true)
  INIT_CODE=$(printf '%s' "${INIT_RESP}" | json_code || true)
  if [[ "${INIT_CODE}" == "0" ]]; then
    echo "  ✓ 已初始化管理员用户 ${NACOS_USERNAME}"
  elif [[ "${INIT_CODE}" != "409" ]]; then
    echo "  ✗ 管理员初始化失败: ${INIT_RESP}" >&2
    exit 1
  fi

  LOGIN_RESP=$(curl -s --max-time 10 -X POST "${BASE}/nacos/v3/auth/user/login" \
    --data-urlencode "username=${NACOS_USERNAME}" \
    --data-urlencode "password=${NACOS_PASSWORD}" || true)
  TOKEN=$(printf '%s' "${LOGIN_RESP}" | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p' || true)
  if [[ -z "${TOKEN}" ]]; then
    echo "  ✗ 登录 Nacos 失败: ${LOGIN_RESP}" >&2
    exit 1
  fi
  AUTH_ARGS=(-H "accessToken: ${TOKEN}")
fi

if [[ "${TENANT}" != "public" ]]; then
  NS_LIST=$(curl -s --max-time 10 "${AUTH_ARGS[@]}" "${BASE}/nacos/v3/admin/core/namespace/list" || true)
  if printf '%s' "${NS_LIST}" | grep -q "\"namespace\":\"${TENANT}\""; then
    echo "  ✓ 命名空间 ${TENANT} 已存在"
  else
    NS_RESP=$(curl -s --max-time 10 -X POST "${AUTH_ARGS[@]}" "${BASE}/nacos/v3/admin/core/namespace" \
      --data-urlencode "namespaceId=${TENANT}" \
      --data-urlencode "namespaceName=${TENANT}" \
      --data-urlencode "namespaceDesc=${TENANT}" || true)
    if [[ "$(printf '%s' "${NS_RESP}" | json_code || true)" == "0" ]]; then
      echo "  ✓ 已创建命名空间 ${TENANT}"
    else
      echo "  ✗ 创建命名空间 ${TENANT} 失败: ${NS_RESP}" >&2
      exit 1
    fi
  fi
fi

count=0
for file in "${DIR}"/*.yaml; do
  dataId=$(basename "$file")
  RESP=$(curl -s --max-time 10 -X POST "${AUTH_ARGS[@]}" "${BASE}/nacos/v3/admin/cs/config" \
    --data-urlencode "dataId=${dataId}" \
    --data-urlencode "groupName=${GROUP}" \
    --data-urlencode "namespaceId=${TENANT}" \
    --data-urlencode "type=yaml" \
    --data-urlencode "content@${file}" || true)
  if [[ "$(printf '%s' "${RESP}" | json_code || true)" == "0" ]]; then
    echo "  ✓ ${dataId}"
    count=$((count + 1))
  else
    echo "  ✗ ${dataId} 发布失败: ${RESP:-连接失败}" >&2
    echo "    请确认 Nacos 已启动且 NACOS_SERVER_ADDRS/NACOS_USERNAME/NACOS_PASSWORD 正确" >&2
    exit 1
  fi
done

echo "已 upsert ${count} 个配置到 Nacos ${BASE} (group=${GROUP}, namespace='${TENANT}')"
