#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname "$SCRIPT_DIR")"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.8
COMPOSE_DIR="gitea"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

GITEA_PORT=$(get_gitea_node_port_with_host_no $HOST_NO)
echo "当前节点 gitea 端口: $GITEA_PORT"
POSTGRES_HA_PORT=${POSTGRES_HA_PORT:-25432}
echo "当前节点 postgres HA 端口: $POSTGRES_HA_PORT"

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		NETWORK_NAME=$NETWORK_NAME \
		NODE_HOST_IP=$NODE_HOST_IP \
		EXTRA_HOSTS=$EXTRA_HOSTS \
		GITEA_PORT=$GITEA_PORT \
		POSTGRES_HA_PORT=$POSTGRES_HA_PORT \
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
