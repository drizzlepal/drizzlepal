#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname "$(dirname "$SCRIPT_DIR")")"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.16
COMPOSE_DIR="minio/cluster"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR

MINIO_CLUSTER_NODE_COUNT=4
echo "有效 minio 节点数: $MINIO_CLUSTER_NODE_COUNT"

if [ "$HOST_NO" -gt "$MINIO_CLUSTER_NODE_COUNT" ]; then
	echo "当前节点 ${HOST_NAME} (HOST_NO=${HOST_NO}) 超出有效 minio 节点范围 1..${MINIO_CLUSTER_NODE_COUNT}，跳过执行"
	exit 0
fi

MINIO_API_PORT=$(get_minio_api_port_with_host_no $HOST_NO)
MINIO_CONSOLE_PORT=$(get_minio_console_port_with_host_no $HOST_NO)
echo "当前节点 minio API 端口: $MINIO_API_PORT"
echo "当前节点 minio Console 端口: $MINIO_CONSOLE_PORT"

MINIO_CLUSTER_VOLUMES=""
for CURRENT_HOST_NO in 1 2 3 4; do
	MINIO_CLUSTER_VOLUMES="${MINIO_CLUSTER_VOLUMES}http://node0${CURRENT_HOST_NO}-contained/data "
done
MINIO_CLUSTER_VOLUMES=${MINIO_CLUSTER_VOLUMES% }
echo "当前节点 minio 集群 volumes: $MINIO_CLUSTER_VOLUMES"

MINIO_DATA_DIR="$CONFIG_DIR/temp_data/$ENV_NAME/$HOST_NAME"
mkdir -p "$MINIO_DATA_DIR"
docker run --rm -v "$MINIO_DATA_DIR:/data" alpine sh -lc 'chmod -R 777 /data'

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		NETWORK_NAME=$NETWORK_NAME \
		NODE_HOST_IP=$NODE_HOST_IP \
		EXTRA_HOSTS=$EXTRA_HOSTS \
		MINIO_API_PORT=$MINIO_API_PORT \
		MINIO_CONSOLE_PORT=$MINIO_CONSOLE_PORT \
		MINIO_CLUSTER_VOLUMES="$MINIO_CLUSTER_VOLUMES" \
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
