#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.6
COMPOSE_DIR="postgres/cluster/18"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 postgres 节点数: $MAX_NODE_COUNT"

if [ "$HOST_NO" -gt "$MAX_NODE_COUNT" ]; then
	echo "当前节点 ${HOST_NAME} (HOST_NO=${HOST_NO}) 超出有效 postgres 节点范围 1..${MAX_NODE_COUNT}，跳过执行"
	exit 0
fi

POSTGRES_PORT=$(get_postgres_18_node_port_with_host_no $HOST_NO)
echo "当前节点 postgres 端口: $POSTGRES_PORT"
PATRONI_PORT=$(get_postgres_18_node_port_with_host_no $(expr $HOST_NO + $MAX_NODE_COUNT))
echo "当前节点 patroni 端口: $PATRONI_PORT"
PATRONI_SCOPE=$PROJECT_NAME-$ENV_NAME
echo "当前节点 patroni 集群名: $PATRONI_SCOPE"
PATRONI_NODE_NAME=$PATRONI_SCOPE-$HOST_NAME
echo "当前节点 patroni 节点名: $PATRONI_NODE_NAME"
PATRONI_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)
echo "当前主机 IP: $PATRONI_HOST_IP"
POSTGRES_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)
echo "当前 postgres 主机 IP: $POSTGRES_HOST_IP"
ETCD_PATRONI_ENDPOINTS=""

# 拼接最大节点数内的 ETCD_PATRONI_ENDPOINTS 集群配置
ETCD_PATRONI_ENDPOINTS=""
for CURRENT_HOST_NAME in $HOST_NAMES; do
	# 当前节点编号
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	#判断当前节点编号是否小于最大节点数
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		# 根据当前主机名获取当前节点 IP
		CURRENT_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $CURRENT_HOST_NAME)
		# 获取当前节点端口
		CURRENT_HOST_PORT=$(get_etcd_3_5_node_port_with_host_no $CURRENT_HOST_NO)
		# 拼接 ETCD_INITIAL_CLUSTER etcd1=http://192.168.1.11:2380,etcd2=http://192.168.1.12:2380,etcd3=http://192.168.1.13:2380
		ETCD_PATRONI_ENDPOINTS="${ETCD_PATRONI_ENDPOINTS}${CURRENT_HOST_IP}:${CURRENT_HOST_PORT},"
	fi
done
ETCD_PATRONI_ENDPOINTS=${ETCD_PATRONI_ENDPOINTS%?}
echo "当前节点 patroni etcd 端点配置: $ETCD_PATRONI_ENDPOINTS"

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		HOST_NO=$HOST_NO \
		NETWORK_NAME=$NETWORK_NAME \
		NODE_HOST_IP=$NODE_HOST_IP \
		EXTRA_HOSTS=$EXTRA_HOSTS \
		POSTGRES_PORT=$POSTGRES_PORT \
		PATRONI_PORT=$PATRONI_PORT \
		PATRONI_SCOPE=$PATRONI_SCOPE \
		PATRONI_NODE_NAME=$PATRONI_NODE_NAME \
		PATRONI_HOST_IP=$PATRONI_HOST_IP \
		POSTGRES_HOST_IP=$POSTGRES_HOST_IP \
		ETCD_PATRONI_ENDPOINTS=$ETCD_PATRONI_ENDPOINTS \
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
