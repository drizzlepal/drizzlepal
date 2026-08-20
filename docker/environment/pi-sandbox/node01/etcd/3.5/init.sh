#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname "$SCRIPT_DIR"))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=${DOCKER_NETWORK_BASE}.5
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
		--user="${ROOT_USER}:${ETCD_ROOT_PASSWORD}" \
		"$@"
}

etcdctl_auth_stdin() {
	docker exec \
		-i \
		-e ETCDCTL_API=3 \
		${CONTAINER} \
		etcdctl \
		--endpoints=${ENDPOINT} \
		--user="${ROOT_USER}:${ROOT_PASSWORD}" \
		"$@"
}

# ============================================================
# 通用函数：初始化一个受限权限用户
#
# 参数:
#   $1  用户名
#   $2  密码
#   $3  角色名
#   $4  key 前缀 (以 / 结尾表示前缀范围，如 /db/)
#   $5  权限类型: read | write | readwrite (默认 readwrite)
#
# 用 etcdctl_auth 执行，所以必须在 root 用户已存在、
# 认证已开启之后调用
# ============================================================
init_etcd_scoped_user() {

	local username="$1"
	local password="$2"
	local role="$3"
	local prefix="$4"
	local perm="${5:-readwrite}"

	echo ""
	echo "================================="
	echo "初始化用户: ${username}"
	echo "角色: ${role}  权限范围: ${prefix}*  权限: ${perm}"
	echo "================================="

	# ---- 创建角色（已存在则忽略报错）----
	set +e
	etcdctl_auth role add "${role}" >/dev/null 2>&1
	set -e

	# ---- 授予角色对应前缀的权限 ----
	etcdctl_auth role grant-permission \
		--prefix=true \
		"${role}" \
		"${perm}" \
		"${prefix}"

	# ---- 检查用户是否存在 ----
	set +e
	etcdctl_auth user get "${username}" >/dev/null 2>&1
	USER_EXISTS=$?
	set -e

	if [ ${USER_EXISTS} -ne 0 ]; then
		etcdctl_auth user add \
			"${username}" \
			--interactive=false \
			--new-user-password="${password}"
	else
		echo "用户 ${username} 已存在，删除后重建以更新密码"
		etcdctl_auth user delete "${username}"
		etcdctl_auth user add \
			"${username}" \
			--interactive=false \
			--new-user-password="${password}"
	fi

	# ---- 绑定角色 ----
	etcdctl_auth user grant-role \
		"${username}" \
		"${role}"

	echo "用户 ${username} 初始化完成"
}

# ============================================================
# 检查认证状态
# ============================================================

echo "================================="
echo "检查 etcd 认证状态"
echo "================================="

AUTH_ENABLED=false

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
# 已开启认证：直接补齐/校验 patroni 用户后退出
# ============================================================

if [ "${AUTH_ENABLED}" = true ]; then

	echo ""
	echo "================================="
	echo "认证已经存在"
	echo "================================="

	etcdctl_auth put \
		/etcd/auth/check \
		success

	echo "etcd 认证验证成功"

	# 幂等：即使认证已开启，也确保 patroni 账号存在/权限正确
	init_etcd_scoped_user \
		"${ETCD_PATRONI_USER}" \
		"${ETCD_PATRONI_PASSWORD}" \
		"${ETCD_PATRONI_ROLE}" \
		"${ETCD_PATRONI_PREFIX}" \
		"readwrite"

	exit 0

fi

# ============================================================
# 初始化认证（首次）
# ============================================================

echo ""
echo "================================="
echo "创建 root 用户"
echo "================================="

etcdctl user add \
	${ROOT_USER} \
	--interactive=false \
	--new-user-password="${ETCD_ROOT_PASSWORD}"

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
echo "验证 root"
echo "================================="

etcdctl_auth endpoint health

etcdctl_auth put \
	/etcd/auth/test \
	success

# ============================================================
# 初始化 patroni 受限用户
# ============================================================

init_etcd_scoped_user \
	"${ETCD_PATRONI_USER}" \
	"${ETCD_PATRONI_PASSWORD}" \
	"${ETCD_PATRONI_ROLE}" \
	"${ETCD_PATRONI_PREFIX}" \
	"readwrite"

echo ""
echo "================================="
echo "etcd 认证初始化完成"
echo ""
echo "root 用户名: ${ROOT_USER}"
echo "root 密码: ${ETCD_ROOT_PASSWORD}"
echo "patroni 用户名: ${ETCD_PATRONI_USER}"
echo "patroni 密码: ${ETCD_PATRONI_PASSWORD}"
echo "patroni 权限范围: ${ETCD_PATRONI_PREFIX}*"
echo "================================="
