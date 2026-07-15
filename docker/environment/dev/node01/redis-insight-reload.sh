#!/bin/bash

echo "========================================================================================================================"
HOST_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $HOST_DIR/../../../scripts/docker-common.sh
echo "主机目录: $HOST_DIR"
HOST_NAME="$(basename "$HOST_DIR")"
echo "主机名: $HOST_NAME"
HOST_NO=$(extract_trailing_number $HOST_NAME)
echo "主机编号: $HOST_NO"
ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
echo "环境目录: $ENV_DIR"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
echo "环境名: $ENV_NAME"
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/redis/insight" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_FILE="docker-compose.yaml"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
echo "配置文件路径: $CONFIG_PATH"
echo "========================================================================================================================"

load_path_env_file $ENV_DIR

load_path_env_file $COMMON_DIR

ensure_normal_network

NODE_HOST_IP=$(get_host_ip_with_host_no 99)
echo "当前主机 IP: $NODE_HOST_IP"

PROJECT_NAME=$(get_compose_project_name)

docker_compose_run() {
	ENV_NAME=$ENV_NAME NODE_HOST_IP=$NODE_HOST_IP HOST_NAME=$HOST_NAME REDISINSIGHT_PORT=$REDISINSIGHT_PORT \
		docker compose \
		-p $PROJECT_NAME \
		-f $CONFIG_PATH \
		--env-file $COMMON_DIR/.env \
		--env-file $COMMON_DIR/.env.local \
		--env-file $ENV_DIR/.env \
		--env-file $ENV_DIR/.env.local \
		"$@"
}

docker_compose_run config
docker_compose_run down && docker_compose_run up -d && docker_compose_run logs -f --tail 100
