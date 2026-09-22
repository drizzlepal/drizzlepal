#!/usr/bin/env bash
# nexus3 数据目录清理: down 之后、up 之前执行
# 清空全部数据并预建 etc/(属主 200), 避免 docker 以 root 重建挂载点父目录导致容器崩溃
# 用法: bash docker/scripts/nexus3-clean.sh
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
DATA_DIR="$DEV_DIR/data/nexus3"

docker run --rm -v "$DATA_DIR:/d" alpine sh -c '
  rm -rf /d/* /d/.[!.]* 2>/dev/null || true
  mkdir -p /d/etc
  chown -R 200:200 /d
  chmod 755 /d /d/etc
'
echo "[nexus3] data dir cleaned (owner 200:200, etc/ pre-created)"
