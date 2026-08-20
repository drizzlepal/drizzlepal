#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.13
COMPOSE_DIR="mgr/8.0/proxysql"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 MGR 节点数: $MAX_NODE_COUNT"

if [ "$HOST_NO" -gt "$MAX_NODE_COUNT" ]; then
	echo "当前节点 ${HOST_NAME} (HOST_NO=${HOST_NO}) 超出有效 MGR 节点范围 1..${MAX_NODE_COUNT}，跳过 ProxySQL 执行"
	exit 0
fi

PROXYSQL_BACKEND_SERVERS=""

# 构建所有节点的端口变量
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		CURRENT_MYSQL_PORT=$(get_mgr_8_0_mysql_port_with_host_no $CURRENT_HOST_NO)
		CURRENT_HOST_REAL_IP=$(get_ip_by_hostname $HOSTS_FILE $CURRENT_HOST_NAME)
		eval "NODE${CURRENT_HOST_NO}_MYSQL_PORT=${CURRENT_MYSQL_PORT}"
		PROXYSQL_BACKEND_SERVERS="${PROXYSQL_BACKEND_SERVERS}${CURRENT_HOST_NO}:${CURRENT_HOST_REAL_IP}:${CURRENT_MYSQL_PORT},"
	fi
done
PROXYSQL_BACKEND_SERVERS=${PROXYSQL_BACKEND_SERVERS%?}

# ProxySQL 使用 node01 的端口
NODE_HOST_IP=$(get_host_ip_with_host_no 1)

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME ENV_NAME=$ENV_NAME HOST_NAME=$HOST_NAME \
	NETWORK_NAME=$NETWORK_NAME NODE_HOST_IP=$NODE_HOST_IP EXTRA_HOSTS=$EXTRA_HOSTS \
	PROXYSQL_BACKEND_SERVERS=$PROXYSQL_BACKEND_SERVERS \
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
