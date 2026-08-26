#!/usr/bin/env bash
# 初始化 redis 集群（host 网络模式下 6 节点：3 主 + 3 从）
# 用法: redis-cluster-init.sh <6.2|7.2>
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ENV_FILE="$SCRIPT_DIR/../developments/.env"
# shellcheck disable=SC1090
source "$ENV_FILE"

VER="${1:-7.2}"
PREFIX="REDIS${VER//./}_NODE"
PASS_VAR="REDIS${VER//./}_PASSWORD"
PASSWORD="${!PASS_VAR}"

nodes=""
for i in 1 2 3 4 5 6; do
  port_var="${PREFIX}${i}_PORT"
  nodes="$nodes ${DEV_HOST_IP}:${!port_var}"
done

echo ">>> 使用节点: $nodes"
docker run --rm --network host redis:"$VER" redis-cli -a "$PASSWORD" \
  --cluster create $nodes --cluster-replicas 1 --cluster-yes
