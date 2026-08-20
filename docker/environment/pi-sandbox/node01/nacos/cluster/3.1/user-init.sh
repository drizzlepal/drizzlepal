#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname "$(dirname "$(dirname "$SCRIPT_DIR")")")"
source "$HOST_DIR/../../../scripts/docker-common.sh"

ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
ENV_NAME="$(basename "$ENV_DIR")"
HOSTS_FILE="$HOST_DIR/../hosts"

load_path_env_file "$ENV_DIR"
load_path_env_file "$COMMON_DIR"

POSTGRES_HA_PORT=${POSTGRES_HA_PORT:-25432}
POSTGRES_HA_HOST=${POSTGRES_HA_HOST:-$(get_ip_by_hostname "$HOSTS_FILE" node01)}
SUPERUSER=${PATRONI_POSTGRES_SUPERUSER}
SUPERPASS=${PATRONI_POSTGRES_SUPERUSER_PASSWORD}
NACOS_USERNAME=${NACOS_USERNAME:-nacos}
NACOS_PASSWORD=${NACOS_PASSWORD:-nacos}
NACOS_HOST=${NACOS_HOST:-$(get_ip_by_hostname "$HOSTS_FILE" node01)}
NACOS_PORT=${NACOS_PORT:-22001}
PG_CLIENT_CONTAINER=$(docker ps --format '{{.Names}}' | grep "^drizzlepal-postgres-cluster-18-${ENV_NAME}-node[0-9]\+$" | head -n 1)

if [ -z "$PG_CLIENT_CONTAINER" ]; then
	echo "错误: 未找到可用的 Postgres Cluster 容器，请先启动 Postgres Cluster" >&2
	exit 1
fi

pg_exec_super_nacos() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d nacos -v ON_ERROR_STOP=1 "$@"
}

wait_for_nacos_api() {
	local url="http://${NACOS_HOST}:${NACOS_PORT}/nacos/"
	local i
	for i in $(seq 1 60); do
		if curl -fsS "$url" >/dev/null 2>&1; then
			return 0
		fi
		sleep 2
	done
	return 1
}

nacos_login_token() {
	curl -fsS -X POST "http://${NACOS_HOST}:${NACOS_PORT}/nacos/v3/auth/user/login" \
		-H 'Content-Type: application/x-www-form-urlencoded' \
		--data-urlencode "username=$1" \
		--data-urlencode "password=$2" | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p'
}

nacos_create_user() {
	local token="$1"
	curl -fsS -X POST "http://${NACOS_HOST}:${NACOS_PORT}/nacos/v3/auth/user" \
		-H "Authorization: Bearer ${token}" \
		-H 'Content-Type: application/x-www-form-urlencoded' \
		--data-urlencode "username=${NACOS_USERNAME}" \
		--data-urlencode "password=${NACOS_PASSWORD}" >/dev/null
}

nacos_ensure_role() {
	pg_exec_super_nacos -c "INSERT INTO public.roles (username, role) VALUES ('${NACOS_USERNAME}', 'ROLE_ADMIN') ON CONFLICT (username, role) DO NOTHING;"
}

nacos_remove_other_admin_users() {
	pg_exec_super_nacos -c "DELETE FROM public.roles WHERE username <> '${NACOS_USERNAME}' AND username <> 'nacos';"
	pg_exec_super_nacos -c "DELETE FROM public.users WHERE username <> '${NACOS_USERNAME}' AND username <> 'nacos';"
}

wait_for_nacos_api || {
	echo "错误: Nacos API 未在预期时间内就绪: http://${NACOS_HOST}:${NACOS_PORT}" >&2
	exit 1
}

ADMIN_TOKEN=$(nacos_login_token nacos nacos || true)
if [ -z "$ADMIN_TOKEN" ]; then
	echo "错误: 无法使用默认管理员 nacos 登录 Nacos，请先确认集群已启动且默认账号可用" >&2
	exit 1
fi

if [ "$NACOS_USERNAME" = "nacos" ]; then
	if [ "$NACOS_PASSWORD" != "nacos" ]; then
		echo "警告: 当前脚本不再自动修改默认 nacos 管理员密码，保留默认账号 nacos/nacos" >&2
	fi
else
	if ! nacos_login_token "$NACOS_USERNAME" "$NACOS_PASSWORD" >/dev/null 2>&1; then
		nacos_create_user "$ADMIN_TOKEN"
	fi
	echo "说明: 保留默认 nacos/nacos 管理员账号，用于后续脚本幂等重跑时的引导登录" >&2
fi

nacos_ensure_role
nacos_remove_other_admin_users
