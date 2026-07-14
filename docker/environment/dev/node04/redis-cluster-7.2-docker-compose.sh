#!/bin/bash

echo "========================================================================================================================"
HOST_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $HOST_DIR/../../../scripts/docker-functions.sh
source $HOST_DIR/../../../../bash/shell-common.sh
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
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/redis/cluster" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_FILE="docker-compose-7.2.yaml"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
echo "配置文件路径: $CONFIG_PATH"
echo "========================================================================================================================"

source $ENV_DIR/.env
echo "加载$ENV_DIR/.env：
$(cat $ENV_DIR/.env)"

source $ENV_DIR/.env.local
echo "加载$ENV_DIR/.env.local：
$(cat $ENV_DIR/.env.local)"

source $COMMON_DIR/.env
echo "加载$COMMON_DIR/.env：
$(cat $COMMON_DIR/.env)"

source $COMMON_DIR/.env.local
echo "加载$COMMON_DIR/.env.local：
$(cat $COMMON_DIR/.env.local)"

ensure_network drizzlepal-$ENV_NAME "$DOCKER_SUBNET_PREFIX.0/24" $DOCKER_SUBNET_PREFIX.1

NODE_HOST_IP="$DOCKER_SUBNET_PREFIX.1${HOST_NO}"
echo "当前主机 IP: $NODE_HOST_IP"
REDIS_NODE_PORT=$(expr $REDIS_PORT_BASE + $HOST_NO)
echo "当前节点端口: $REDIS_NODE_PORT"

PROJECT_NAME="$ENV_NAME-$HOST_NAME-$(to_lower $(echo "$CONFIG_PATH" | base64))"
echo "docker compose 项目名: $PROJECT_NAME"
ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME NODE_HOST_IP=$NODE_HOST_IP REDIS_NODE_PORT=$REDIS_NODE_PORT \
	docker compose \
	-p $PROJECT_NAME \
	-f $CONFIG_PATH \
	--env-file $COMMON_DIR/.env \
	--env-file $COMMON_DIR/.env.local \
	--env-file $ENV_DIR/.env \
	--env-file $ENV_DIR/.env.local \
	"$@"
