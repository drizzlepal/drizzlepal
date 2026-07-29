#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.13
COMPOSE_DIR="mgr/8.0/proxysql"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 MGR 节点数: $MAX_NODE_COUNT"

# 构建所有节点的端口变量
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		eval "NODE${CURRENT_HOST_NO}_MYSQL_PORT=$(get_mgr_8_0_mysql_port_with_host_no $CURRENT_HOST_NO)"
	fi
done

# ProxySQL 使用 node01 的端口
NODE_HOST_IP=$(get_host_ip_with_host_no 1)
NODE1_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE node01)
NODE2_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE node02)
NODE3_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE node03)
NODE4_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE node04)
NODE5_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE node05)

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME \
	NETWORK_NAME=$NETWORK_NAME NODE_HOST_IP=$NODE_HOST_IP EXTRA_HOSTS=$EXTRA_HOSTS \
	NODE1_HOST_IP=${NODE1_HOST_IP:-} NODE2_HOST_IP=${NODE2_HOST_IP:-} \
	NODE3_HOST_IP=${NODE3_HOST_IP:-} NODE4_HOST_IP=${NODE4_HOST_IP:-} \
	NODE5_HOST_IP=${NODE5_HOST_IP:-} \
	NODE1_MYSQL_PORT=${NODE1_MYSQL_PORT:-} NODE2_MYSQL_PORT=${NODE2_MYSQL_PORT:-} \
	NODE3_MYSQL_PORT=${NODE3_MYSQL_PORT:-} NODE4_MYSQL_PORT=${NODE4_MYSQL_PORT:-} \
	NODE5_MYSQL_PORT=${NODE5_MYSQL_PORT:-} \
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
