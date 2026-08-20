#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
HOST_NAME="$(basename "$HOST_DIR")"
COMPOSE_DIR="nacos/without-auth"
DATA_DIR="$HOST_DIR/../../../compose/$COMPOSE_DIR/temp_data/$ENV_NAME/$HOST_NAME"

echo "========== Nacos 免登录节点数据目录初始化 =========="
mkdir -p "$DATA_DIR/data"
mkdir -p "$DATA_DIR/logs"
echo "数据目录: $DATA_DIR"
echo "========== 初始化完成 =========="
