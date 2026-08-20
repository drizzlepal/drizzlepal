#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname "$SCRIPT_DIR")"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.9
COMPOSE_DIR="nexus3"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

NEXUS_PORT=${NEXUS_PORT:-8081}
echo "当前节点 nexus3 端口: $NEXUS_PORT"

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		NETWORK_NAME=$NETWORK_NAME \
		NODE_HOST_IP=$NODE_HOST_IP \
		EXTRA_HOSTS=$EXTRA_HOSTS \
		NEXUS_PORT=$NEXUS_PORT \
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
