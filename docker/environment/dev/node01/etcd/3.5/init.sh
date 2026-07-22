#!/bin/bash

echo "========================================================================================================================"
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.5
COMPOSE_DIR="etcd/3.5"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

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
