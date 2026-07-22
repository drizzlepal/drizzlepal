#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.2
COMPOSE_DIR="redis/cluster/7.2"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

REDIS_NODE_PORT=$(get_redis_7_2_node_port_with_host_no $HOST_NO)
echo "当前节点端口: $REDIS_NODE_PORT"
REDIS_NODE_BUS_PORT=$(get_redis_7_2_node_port_with_host_no $(expr $HOST_NO + 10000))
echo "当前节点BUS端口: $REDIS_NODE_BUS_PORT"
REDIS_ANNOUNCE_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)
echo "当前主机 IP: $REDIS_ANNOUNCE_IP"

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME NETWORK_NAME=$NETWORK_NAME NODE_HOST_IP=$NODE_HOST_IP REDIS_ANNOUNCE_IP=$REDIS_ANNOUNCE_IP REDIS_NODE_PORT=$REDIS_NODE_PORT REDIS_NODE_BUS_PORT=$REDIS_NODE_BUS_PORT EXTRA_HOSTS=$EXTRA_HOSTS \
		docker compose \
		-p $DOCKER_COMPOSE_PROJECT_NAME \
		-f $COMPILATION_CONFIG_PATH \
		--env-file $COMMON_DIR/.env \
		--env-file $COMMON_DIR/.env.local \
		--env-file $ENV_DIR/.env \
		--env-file $ENV_DIR/.env.local \
		"$@"
}

docker_compose config >$RUNNING_CONFIG_PATH

docker_compose $@
