#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
echo "主机目录: $HOST_DIR"
ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
echo "环境目录: $ENV_DIR"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
echo "环境名: $ENV_NAME"
HOST_NAME="$(basename "$HOST_DIR")"
HOST_NAMES=$(list_child_dir_names "$ENV_DIR")
echo "子主机名: $HOST_NAMES"
echo "主机名: $HOST_NAME"
HOST_NO=$(extract_trailing_number $HOST_NAME)
arr=($HOST_NAMES)
HOST_TOTAL=${#arr[@]}
HOST_NO=$(expr $HOST_NO + $HOST_TOTAL)
echo "主机编号: $HOST_NO"
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/redis/cluster" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_FILE="docker-compose-6.2-init.yaml"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
echo "配置文件路径: $CONFIG_PATH"
echo "========================================================================================================================"

load_path_env_file $ENV_DIR

load_path_env_file $COMMON_DIR

REDIS_CLUSTER_NODES=""
for HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $HOST_NAME)
	CURRENT_HOST_NO=$(expr $CURRENT_HOST_NO + $HOST_TOTAL)
	CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
	CURRENT_REDIS_NODE_PORT=$(get_redis_node_port_with_host_no $CURRENT_HOST_NO)
	REDIS_CLUSTER_NODES="$REDIS_CLUSTER_NODES $CURRENT_HOST_IP:$CURRENT_REDIS_NODE_PORT"
done

PROJECT_NAME=$(get_compose_project_name)

NODE01_REDIS_PORT=$(get_redis_node_port_with_host_no 1)
NODE01_REDIS_IP=$(get_host_ip_with_host_no 1)

docker_compose_run() {
	ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME NODE_HOST_IP=$NODE_HOST_IP REDIS_NODE_PORT=$REDIS_NODE_PORT REDIS_CLUSTER_NODES=$REDIS_CLUSTER_NODES NODE01_REDIS_PORT=$NODE01_REDIS_PORT NODE01_REDIS_IP=$NODE01_REDIS_IP \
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
