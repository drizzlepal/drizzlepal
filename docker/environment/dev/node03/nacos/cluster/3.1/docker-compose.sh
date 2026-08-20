#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.14
COMPOSE_DIR="nacos/cluster/3.1"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 Nacos 节点数: $MAX_NODE_COUNT"

NACOS_MEMBER_ADDR_MODE=${NACOS_MEMBER_ADDR_MODE:-container_ip}
echo "Nacos 集群成员地址模式: $NACOS_MEMBER_ADDR_MODE"

if [ "$HOST_NO" -gt "$MAX_NODE_COUNT" ]; then
	echo "当前节点 ${HOST_NAME} (HOST_NO=${HOST_NO}) 超出有效 Nacos 节点范围 1..${MAX_NODE_COUNT}，跳过执行"
	exit 0
fi

NACOS_NODE_PORT=$(get_nacos_3_1_port_with_host_no $HOST_NO)
echo "当前节点 Nacos 对外主端口: $NACOS_NODE_PORT"
NACOS_NODE_GRPC_PORT=$(get_nacos_3_1_grpc_port_with_host_no $HOST_NO)
echo "当前节点 Nacos 对外 gRPC 端口: $NACOS_NODE_GRPC_PORT"
NACOS_NODE_CONSOLE_PORT=$(get_nacos_3_1_console_port_with_host_no $HOST_NO)
echo "当前节点 Nacos 对外控制台端口: $NACOS_NODE_CONSOLE_PORT"
NACOS_NODE_GRPC_TLS_PORT=$(get_nacos_3_1_grpc_tls_port_with_host_no $HOST_NO)
echo "当前节点 Nacos 对外 gRPC TLS 端口: $NACOS_NODE_GRPC_TLS_PORT"
NACOS_NODE_RAFT_PORT=$(get_nacos_3_1_raft_port_with_host_no $HOST_NO)
echo "当前节点 Nacos 对外 raft 端口: $NACOS_NODE_RAFT_PORT"
POSTGRES_HA_PORT=${POSTGRES_HA_PORT:-25432}
POSTGRES_HA_HOST=$(get_ip_by_hostname $HOSTS_FILE node01)
echo "当前节点 Postgres HA 地址: $POSTGRES_HA_HOST:$POSTGRES_HA_PORT"

NACOS_SERVERS=""
NACOS_MEMBER_LIST=""
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		case "$NACOS_MEMBER_ADDR_MODE" in
		host_ip)
			CURRENT_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $CURRENT_HOST_NAME)
			;;
		container_ip|*)
			CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
			;;
		esac
		CURRENT_NODE_PORT=$(get_nacos_3_1_port_with_host_no $CURRENT_HOST_NO)
		CURRENT_NODE_RAFT_PORT=$(get_nacos_3_1_raft_port_with_host_no $CURRENT_HOST_NO)
		NACOS_SERVERS="${NACOS_SERVERS}${CURRENT_HOST_IP}:${CURRENT_NODE_PORT} "
		NACOS_MEMBER_LIST="${NACOS_MEMBER_LIST}${CURRENT_HOST_IP}:${CURRENT_NODE_PORT}?raft_port=${CURRENT_NODE_RAFT_PORT},"
	fi
done
NACOS_SERVERS=$(printf '%s' "$NACOS_SERVERS" | sed 's/[[:space:]]*$//')
NACOS_MEMBER_LIST=${NACOS_MEMBER_LIST%?}
echo "NACOS_SERVERS: $NACOS_SERVERS"
echo "NACOS_MEMBER_LIST: $NACOS_MEMBER_LIST"

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		NETWORK_NAME=$NETWORK_NAME \
		NODE_HOST_IP=$NODE_HOST_IP \
		EXTRA_HOSTS=$EXTRA_HOSTS \
		NACOS_NODE_PORT=$NACOS_NODE_PORT \
		NACOS_NODE_GRPC_PORT=$NACOS_NODE_GRPC_PORT \
		NACOS_NODE_CONSOLE_PORT=$NACOS_NODE_CONSOLE_PORT \
		NACOS_NODE_GRPC_TLS_PORT=$NACOS_NODE_GRPC_TLS_PORT \
		NACOS_NODE_RAFT_PORT=$NACOS_NODE_RAFT_PORT \
		NACOS_MEMBER_ADDR_MODE=$NACOS_MEMBER_ADDR_MODE \
		NACOS_SERVERS="$NACOS_SERVERS" \
		NACOS_MEMBER_LIST=$NACOS_MEMBER_LIST \
		POSTGRES_HA_PORT=$POSTGRES_HA_PORT \
		PG_HOST=$POSTGRES_HA_HOST \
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
