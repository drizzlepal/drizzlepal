#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
DOCKER_SUBNET_PREFIX=133.194.5
COMPOSE_DIR="etcd/3.5"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
source $HOST_DIR/../../../scripts/docker-common.sh
echo "主机目录: $HOST_DIR"
ENV_DIR="$(dirname "$HOST_DIR")"
load_path_env_file $ENV_DIR
COMMON_DIR="$(dirname "$ENV_DIR")"
load_path_env_file $COMMON_DIR
echo "环境目录: $ENV_DIR"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
echo "环境名: $ENV_NAME"
HOST_NAMES=$(list_child_dir_names "$ENV_DIR")
echo "子主机列表: $HOST_NAMES"
HOST_NAME="$(basename "$HOST_DIR")"
echo "主机名: $HOST_NAME"
HOST_NO=$(extract_trailing_number $HOST_NAME)
echo "主机编号: $HOST_NO"
arr=($HOST_NAMES)
HOST_TOTAL=${#arr[@]}
echo "主机总数: $HOST_TOTAL"
REAL_HOSTS=$(hosts_to_compose $HOSTS_FILE)
echo "主机文件: 
$REAL_HOSTS"
EXTRA_HOSTS="$REAL_HOSTS
"
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
	KEY_VALUE=$'"'$CURRENT_HOST_NAME-contained:$CURRENT_HOST_IP$'"'
	EXTRA_HOSTS="$EXTRA_HOSTS    - $KEY_VALUE"$'\n'
done
echo "EXTRA_HOSTS: 
$EXTRA_HOSTS"
CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/$COMPOSE_DIR" && pwd)"
echo "配置数据目录：$CONFIG_DIR"
CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
COMPILATION_CONFIG_FILE=compilation.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
COMPILATION_CONFIG_PATH="$CONFIG_DIR/$COMPILATION_CONFIG_FILE"
RUNNING_CONFIG_FILE=running.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
RUNNING_CONFIG_PATH="$CONFIG_DIR/$RUNNING_CONFIG_FILE"
awk -v repl="$EXTRA_HOSTS" '
/EXTRA_HOSTS/{print repl; next}
{print}
' $CONFIG_PATH >$COMPILATION_CONFIG_PATH
echo "配置文件路径: $COMPILATION_CONFIG_PATH"
PROJECT_NAME="${COMPOSE_DIR//\//-}"
PROJECT_NAME="${PROJECT_NAME//./-}"
echo "项目名: $PROJECT_NAME"
DOCKER_COMPOSE_PROJECT_NAME=$HOST_NAME-$PROJECT_NAME
echo "docker compose 项目名: $DOCKER_COMPOSE_PROJECT_NAME"
NETWORK_NAME=drizzlepal-$ENV_NAME-$PROJECT_NAME
ensure_normal_network
NODE_HOST_IP=$(get_host_ip_with_host_no $HOST_NO)
echo "当前节点 IP: $NODE_HOST_IP"
echo "========================================================================================================================"

set -e

# ============================================================
# 配置
# ============================================================

CONTAINER="drizzlepal-${PROJECT_NAME}-${ENV_NAME}-${HOST_NAME}"

ETCD_NODE_PORT=$(get_etcd_3_5_node_port_with_host_no $HOST_NO)
echo "当前节点客户端端口: $ETCD_NODE_PORT"

ENDPOINT="http://${NODE_HOST_IP}:${ETCD_NODE_PORT}"

ROOT_USER="root"

ROOT_PASSWORD="${ETCD_ROOT_PASSWORD}"

# ============================================================
# etcdctl 封装
# ============================================================

etcdctl() {

	docker exec \
		-e ETCDCTL_API=3 \
		${CONTAINER} \
		etcdctl \
		--endpoints=${ENDPOINT} \
		"$@"

}

etcdctl_auth() {

	etcdctl \
		--user="${ROOT_USER}:${ROOT_PASSWORD}" \
		"$@"

}

# ============================================================
# 检查认证状态
# ============================================================

echo "================================="
echo "检查 etcd 认证状态"
echo "================================="

AUTH_ENABLED=false

# 先尝试匿名 health
set +e

etcdctl endpoint health >/dev/null 2>&1

ANON_RESULT=$?

set -e

if [ ${ANON_RESULT} -ne 0 ]; then

	echo "匿名访问失败，尝试 root 用户"

	set +e

	etcdctl_auth endpoint health >/dev/null 2>&1

	ROOT_RESULT=$?

	set -e

	if [ ${ROOT_RESULT} -eq 0 ]; then
		AUTH_ENABLED=true
	fi

fi

# ============================================================
# 检查健康
# ============================================================

echo ""
echo "================================="
echo "检查 etcd 状态"
echo "================================="

if [ "${AUTH_ENABLED}" = true ]; then

	echo "认证已开启，使用 root 用户"

	etcdctl_auth endpoint health

else

	echo "认证未开启，匿名访问"

	etcdctl endpoint health

fi

echo ""
echo "etcd 正常"

# ============================================================
# 已开启认证，直接验证
# ============================================================

if [ "${AUTH_ENABLED}" = true ]; then

	echo ""
	echo "================================="
	echo "认证已经存在"
	echo "================================="

	etcdctl_auth put \
		/etcd/auth/check \
		success

	echo ""
	echo "etcd 认证验证成功"

	exit 0

fi

# ============================================================
# 初始化认证
# ============================================================

echo ""
echo "================================="
echo "创建 root 用户"
echo "================================="

etcdctl user add \
	${ROOT_USER} \
	--interactive=false \
	--new-user-password="${ROOT_PASSWORD}"

echo ""
echo "================================="
echo "授权 root 角色"
echo "================================="

etcdctl user grant-role \
	${ROOT_USER} \
	root

echo ""
echo "================================="
echo "开启认证"
echo "================================="

etcdctl auth enable

echo ""
echo "================================="
echo "验证"
echo "================================="

etcdctl_auth endpoint health

etcdctl_auth put \
	/etcd/auth/test \
	success

echo ""
echo "================================="
echo "etcd 认证初始化完成"
echo ""
echo "用户名: ${ROOT_USER}"
echo "密码: ${ROOT_PASSWORD}"
echo "================================="
