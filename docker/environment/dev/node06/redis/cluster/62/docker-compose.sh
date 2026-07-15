#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
echo "主机目录: $HOST_DIR"
ENV_DIR="$(dirname "$HOST_DIR")"
load_path_env_file $ENV_DIR
COMMON_DIR="$(dirname "$ENV_DIR")"
load_path_env_file $COMMON_DIR
echo "环境目录: $ENV_DIR"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
echo "环境名: $ENV_NAME"
HOST_NAMES=$(list_child_dir_names "$ENV_DIR")
echo "子主机名: $HOST_NAMES"
HOST_NAME="$(basename "$HOST_DIR")"
HOST_NAME=$ENV_NAME-62-$HOST_NAME
echo "主机名: $HOST_NAME"
HOST_NO=$(extract_trailing_number $HOST_NAME)
arr=($HOST_NAMES)
HOST_TOTAL=${#arr[@]}
HOST_NO=$(expr $HOST_NO + $HOST_TOTAL)
echo "主机编号: $HOST_NO"
EXTRA_HOSTS=""
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NAME=$ENV_NAME-62-$CURRENT_HOST_NAME
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	CURRENT_HOST_NO=$(expr $CURRENT_HOST_NO + $HOST_TOTAL)
	CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
	KEY_VALUE=$'"'$CURRENT_HOST_NAME:$CURRENT_HOST_IP$'"'
	EXTRA_HOSTS="$EXTRA_HOSTS    - $KEY_VALUE"$'\n'
done
echo "EXTRA_HOSTS: $EXTRA_HOSTS"
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/redis/cluster" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_FILE="docker-compose-6.2.yaml"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
RUNNING_CONFIG_FILE=$CONFIG_FILE".running"
RUNNING_CONFIG_PATH="$CONFIG_DIR/$RUNNING_CONFIG_FILE"
awk -v repl="$EXTRA_HOSTS" '
/EXTRA_HOSTS/{print repl; next}
{print}
' $CONFIG_PATH >$RUNNING_CONFIG_PATH
echo "配置文件路径: $RUNNING_CONFIG_PATH"
echo "========================================================================================================================"

ensure_normal_network

NODE_HOST_IP=$(get_host_ip_with_host_no $HOST_NO)
echo "当前主机 IP: $NODE_HOST_IP"
REDIS_NODE_PORT=$(get_redis_node_port_with_host_no $HOST_NO)
echo "当前节点端口: $REDIS_NODE_PORT"

PROJECT_NAME=$(get_compose_project_name)

ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME NODE_HOST_IP=$NODE_HOST_IP REDIS_NODE_PORT=$REDIS_NODE_PORT EXTRA_HOSTS=$EXTRA_HOSTS \
	docker compose \
	-p $PROJECT_NAME \
	-f $RUNNING_CONFIG_PATH \
	--env-file $COMMON_DIR/.env \
	--env-file $COMMON_DIR/.env.local \
	--env-file $ENV_DIR/.env \
	--env-file $ENV_DIR/.env.local \
	"$@"
