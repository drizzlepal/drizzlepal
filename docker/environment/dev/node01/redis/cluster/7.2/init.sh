#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.2
COMPOSE_DIR="redis/cluster/7.2"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose-init.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

NODE01_REDIS_PORT=$(get_redis_7_2_node_port_with_host_no 1)
NODE01_REDIS_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)

REDIS_CLUSTER_NODES=""
for HOST_NAME_I in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $HOST_NAME_I)
	CURRENT_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME_I)
	CURRENT_REDIS_NODE_PORT=$(get_redis_7_2_node_port_with_host_no $CURRENT_HOST_NO)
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
