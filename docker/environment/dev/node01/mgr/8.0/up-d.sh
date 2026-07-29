#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# 自动创建数据目录
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
HOST_NAME="$(basename "$HOST_DIR")"
COMPOSE_DIR="mgr/8.0"
DATA_DIR="$HOST_DIR/../../../compose/$COMPOSE_DIR/temp_data/$ENV_NAME/$HOST_NAME"
mkdir -p "$DATA_DIR"

bash $SCRIPT_DIR/docker-compose.sh config
bash $SCRIPT_DIR/docker-compose.sh up -d
