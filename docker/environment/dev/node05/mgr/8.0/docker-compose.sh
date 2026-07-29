#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.12
COMPOSE_DIR="mgr/8.0"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 MGR 节点数: $MAX_NODE_COUNT"

MYSQL_NODE_PORT=$(get_mgr_8_0_mysql_port_with_host_no $HOST_NO)
echo "当前节点 MySQL 端口: $MYSQL_NODE_PORT"
MYSQL_MGR_NODE_PORT=$(get_mgr_8_0_mgr_port_with_host_no $HOST_NO)
echo "当前节点 MGR 内部端口: $MYSQL_MGR_NODE_PORT"

MGR_GROUP_SEEDS=""
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
		CURRENT_HOST_MGR_PORT=$(get_mgr_8_0_mgr_port_with_host_no $CURRENT_HOST_NO)
		MGR_GROUP_SEEDS="${MGR_GROUP_SEEDS}${CURRENT_HOST_IP}:${CURRENT_HOST_MGR_PORT},"
	fi
done
MGR_GROUP_SEEDS=${MGR_GROUP_SEEDS%?}

for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		eval NODE${CURRENT_HOST_NO}_MYSQL_PORT=$(get_mgr_8_0_mysql_port_with_host_no $CURRENT_HOST_NO)
		eval NODE${CURRENT_HOST_NO}_MGR_PORT=$(get_mgr_8_0_mgr_port_with_host_no $CURRENT_HOST_NO)
		eval NODE${CURRENT_HOST_NO}_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
	fi
done

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME HOST_NO=$HOST_NO NETWORK_NAME=$NETWORK_NAME NODE_HOST_IP=$NODE_HOST_IP EXTRA_HOSTS=$EXTRA_HOSTS MYSQL_NODE_PORT=$MYSQL_NODE_PORT MYSQL_MGR_NODE_PORT=$MYSQL_MGR_NODE_PORT MGR_GROUP_SEEDS=$MGR_GROUP_SEEDS NODE1_MYSQL_PORT=${NODE1_MYSQL_PORT:-} NODE2_MYSQL_PORT=${NODE2_MYSQL_PORT:-} NODE3_MYSQL_PORT=${NODE3_MYSQL_PORT:-} NODE4_MYSQL_PORT=${NODE4_MYSQL_PORT:-} NODE5_MYSQL_PORT=${NODE5_MYSQL_PORT:-} NODE1_MGR_PORT=${NODE1_MGR_PORT:-} NODE2_MGR_PORT=${NODE2_MGR_PORT:-} NODE3_MGR_PORT=${NODE3_MGR_PORT:-} NODE4_MGR_PORT=${NODE4_MGR_PORT:-} NODE5_MGR_PORT=${NODE5_MGR_PORT:-} NODE1_HOST_IP=${NODE1_HOST_IP:-} NODE2_HOST_IP=${NODE2_HOST_IP:-} NODE3_HOST_IP=${NODE3_HOST_IP:-} NODE4_HOST_IP=${NODE4_HOST_IP:-} NODE5_HOST_IP=${NODE5_HOST_IP:-} docker compose \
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
