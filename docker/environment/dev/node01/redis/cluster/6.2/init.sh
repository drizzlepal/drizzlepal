#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
DOCKER_SUBNET_PREFIX=133.194.1
COMPOSE_DIR="redis/cluster/6.2"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose-init.yaml"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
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
echo "子主机列表: $HOST_NAMES"
HOST_NAME="$(basename "$HOST_DIR")"
echo "主机名: $HOST_NAME"
HOST_NO=$(extract_trailing_number $HOST_NAME)
echo "主机编号: $HOST_NO"
arr=($HOST_NAMES)
HOST_TOTAL=${#arr[@]}
echo "主机总数: $HOST_TOTAL"
REAL_HOSTS=$(hosts_to_compose $HOSTS_FILE)
echo "主机文件: 
$REAL_HOSTS"
EXTRA_HOSTS="$REAL_HOSTS
"
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
	KEY_VALUE=$'"'$CURRENT_HOST_NAME-contained:$CURRENT_HOST_IP$'"'
	EXTRA_HOSTS="$EXTRA_HOSTS    - $KEY_VALUE"$'\n'
done
echo "EXTRA_HOSTS: 
$EXTRA_HOSTS"
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/$COMPOSE_DIR" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
COMPILATION_CONFIG_FILE=compilation.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
COMPILATION_CONFIG_PATH="$CONFIG_DIR/$COMPILATION_CONFIG_FILE"
RUNNING_CONFIG_FILE=running.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
RUNNING_CONFIG_PATH="$CONFIG_DIR/$RUNNING_CONFIG_FILE"
awk -v repl="$EXTRA_HOSTS" '
/EXTRA_HOSTS/{print repl; next}
{print}
' $CONFIG_PATH >$COMPILATION_CONFIG_PATH
echo "配置文件路径: $COMPILATION_CONFIG_PATH"
PROJECT_NAME="${COMPOSE_DIR//\//-}"
PROJECT_NAME="${PROJECT_NAME//./-}"
echo "项目名: $PROJECT_NAME"
DOCKER_COMPOSE_PROJECT_NAME=$HOST_NAME-$PROJECT_NAME
echo "docker compose 项目名: $DOCKER_COMPOSE_PROJECT_NAME"
NETWORK_NAME=drizzlepal-$ENV_NAME-$PROJECT_NAME
ensure_normal_network
NODE_HOST_IP=$(get_host_ip_with_host_no $HOST_NO)
echo "当前节点 IP: $NODE_HOST_IP"
echo "========================================================================================================================"

NODE01_REDIS_PORT=$(get_redis_6_2_node_port_with_host_no 1)
NODE01_REDIS_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)

REDIS_CLUSTER_NODES=""
for HOST_NAME_I in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $HOST_NAME_I)
	CURRENT_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME_I)
	CURRENT_REDIS_NODE_PORT=$(get_redis_6_2_node_port_with_host_no $CURRENT_HOST_NO)
	REDIS_CLUSTER_NODES="$REDIS_CLUSTER_NODES $CURRENT_HOST_IP:$CURRENT_REDIS_NODE_PORT"
done

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME NETWORK_NAME=$NETWORK_NAME NODE_HOST_IP=$NODE_HOST_IP REDIS_NODE_PORT=$REDIS_NODE_PORT REDIS_CLUSTER_NODES=$REDIS_CLUSTER_NODES NODE01_REDIS_PORT=$NODE01_REDIS_PORT NODE01_REDIS_IP=$NODE01_REDIS_IP \
		docker compose \
		-p $DOCKER_COMPOSE_PROJECT_NAME \
		-f $CONFIG_PATH \
		--env-file $COMMON_DIR/.env \
		--env-file $COMMON_DIR/.env.local \
		--env-file $ENV_DIR/.env \
		--env-file $ENV_DIR/.env.local \
		"$@"
}

docker_compose config >$RUNNING_CONFIG_PATH

docker_compose down && docker_compose up -d && docker_compose logs -f --tail 100
