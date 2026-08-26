#!/usr/bin/env bash
# 开发环境统一操作脚本
# 用法:
#   dev.sh up <服务文件基名>      启动某个服务 (例如 dev.sh up etcd-3.5)
#   dev.sh down <服务文件基名>    停止并移除某个服务
#   dev.sh ps <服务文件基名>      查看某个服务的容器状态
#   dev.sh config <服务文件基名>  校验渲染某个服务 compose
#   dev.sh up-all                 启动 developments 下全部服务
#   dev.sh down-all               停止 developments 下全部服务
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
ENV_FILE="$DEV_DIR/.env"

run() {
  local action="$1" file="$2"
  docker compose --env-file "$ENV_FILE" -f "$DEV_DIR/$file.yml" "$action"
}

case "${1:-up-all}" in
  up)
    [ -n "${2:-}" ] || { echo "需要服务名, 例如: dev.sh up etcd-3.5"; exit 1; }
    run up "$2"
    ;;
  down)
    [ -n "${2:-}" ] || { echo "需要服务名, 例如: dev.sh down etcd-3.5"; exit 1; }
    run down "$2"
    ;;
  ps)
    [ -n "${2:-}" ] || { echo "需要服务名, 例如: dev.sh ps etcd-3.5"; exit 1; }
    run ps "$2"
    ;;
  config)
    [ -n "${2:-}" ] || { echo "需要服务名, 例如: dev.sh config etcd-3.5"; exit 1; }
    run config "$2"
    ;;
  up-all)
    for f in "$DEV_DIR"/*.yml; do
      [ -e "$f" ] || continue
      docker compose --env-file "$ENV_FILE" -f "$f" up -d
    done
    ;;
  down-all)
    for f in "$DEV_DIR"/*.yml; do
      [ -e "$f" ] || continue
      docker compose --env-file "$ENV_FILE" -f "$f" down
    done
    ;;
  *)
    echo "未知命令: $1"
    exit 1
    ;;
esac
