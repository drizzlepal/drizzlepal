#!/usr/bin/env bash
# 端口静态审计:
#   1. .env 中所有 *_PORT 值必须为数字、落在 10000-39999、全局唯一
#   2. nacos 的 gRPC 端口(主+1000/+1001, 协议硬约定)不得与任何声明端口或其他推导端口冲突
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
ENV_FILE="$SCRIPT_DIR/../developments/.env"

declare -A SEEN=()
fail=0

# 允许超出 10000-39999 的例外(第三方写死端口、无法通过环境变量修改):
# kafka-ui 镜像固定监听 8080 且不支持环境变量修改端口
# rocketmq-dashboard 镜像固定监听 8080 且不支持环境变量修改端口
ALLOW_OUT_OF_RANGE="KAFKA_UI_PORT ROCKETMQ_DASHBOARD_PORT"
allowed() { [[ " $ALLOW_OUT_OF_RANGE " == *" $1 "* ]]; }

echo "== 1) 声明端口检查 (.env) =="
while IFS='=' read -r k v; do
  [[ "$k" =~ ^[A-Z0-9_]*PORT[A-Z0-9_]*$ ]] || continue
  [ -n "${v:-}" ] || continue
  if ! [[ "$v" =~ ^[0-9]+$ ]]; then
    echo "[FAIL] $k=$v 不是数字"; fail=1; continue
  fi
  if allowed "$k"; then
    echo "[SKIP] $k=$v 已豁免(第三方固定端口)"
  elif [ "$v" -lt 10000 ] || [ "$v" -gt 39999 ]; then
    echo "[FAIL] $k=$v 超出 10000-39999"; fail=1
  fi
  if [ -n "${SEEN[$v]:-}" ]; then
    echo "[FAIL] $k 与 ${SEEN[$v]} 冲突: $v"; fail=1
  fi
  SEEN[$v]="$k"
done < <(grep -E '^[A-Z0-9_]*PORT[A-Z0-9_]*=' "$ENV_FILE")
echo "声明端口数: ${#SEEN[@]}"

echo "== 2) nacos gRPC 推导端口冲突检查 =="
bases=$(grep -E '^NACOS[A-Z0-9_]*PORT=' "$ENV_FILE" | grep -v CONSOLE | cut -d= -f2)
for b in $bases; do
  for d in 1000 1001; do
    p=$((b + d))
    if [ -n "${SEEN[$p]:-}" ]; then
      echo "[FAIL] 推导端口 $p (${SEEN[$p]}) 与 nacos 主端口 $b +$d 冲突"; fail=1
    elif [ -n "${DERIVED[$p]:-}" ]; then
      echo "[FAIL] 推导端口 $p 重复: ${DERIVED[$p]} 与 主端口$b+$d"; fail=1
    else
      DERIVED[$p]="主端口$b+$d"
    fi
  done
done
echo "推导端口数: ${#DERIVED[@]} (已核对无冲突)"

[ "$fail" -eq 0 ] && echo "== PASS ==" || { echo "== FAIL =="; exit 1; }
