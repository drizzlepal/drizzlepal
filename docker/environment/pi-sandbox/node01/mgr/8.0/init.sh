#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.12
COMPOSE_DIR="mgr/8.0"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

set -e

COMPOSE_DATA_DIR="$HOST_DIR/../../../compose/$COMPOSE_DIR/temp_data"

echo "================================="
echo "创建 MGR 数据目录"
echo "================================="

for CURRENT_HOST_NAME in $HOST_NAMES; do
	DATA_DIR="${COMPOSE_DATA_DIR}/${ENV_NAME}/${CURRENT_HOST_NAME}"
	if [ ! -d "$DATA_DIR" ]; then
		mkdir -p "$DATA_DIR"
		echo "创建目录: $DATA_DIR"
	else
		echo "目录已存在: $DATA_DIR"
	fi
done

PROXYSQL_DATA_DIR="${COMPOSE_DATA_DIR}/${ENV_NAME}/proxysql"
if [ ! -d "$PROXYSQL_DATA_DIR" ]; then
	mkdir -p "$PROXYSQL_DATA_DIR"
	echo "创建目录: $PROXYSQL_DATA_DIR"
else
	echo "目录已存在: $PROXYSQL_DATA_DIR"
fi

echo ""
echo "================================="
echo "MGR 数据目录初始化完成"
echo "================================="
