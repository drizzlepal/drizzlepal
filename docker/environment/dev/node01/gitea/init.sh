#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname "$SCRIPT_DIR")"
source "$HOST_DIR/../../../scripts/docker-common.sh"

ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
ENV_NAME="$(basename "$ENV_DIR")"
HOSTS_FILE="$HOST_DIR/../hosts"

load_path_env_file "$ENV_DIR"
load_path_env_file "$COMMON_DIR"

POSTGRES_HA_PORT=${POSTGRES_HA_PORT:-25432}
POSTGRES_HA_HOST=${POSTGRES_HA_HOST:-$(get_ip_by_hostname "$HOSTS_FILE" node01)}
GITEA_DB="${GITEA_DB_NAME:-gitea}"
GITEA_USER="${GITEA_DB_USER:-gitea}"
GITEA_PASS="${GITEA_DB_PASSWORD:-}"
SUPERUSER="${PATRONI_POSTGRES_SUPERUSER}"
SUPERPASS="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}"
PG_CLIENT_CONTAINER=$(docker ps --format '{{.Names}}' | grep "^drizzlepal-postgres-cluster-18-${ENV_NAME}-node[0-9]\+$" | head -n 1)

if [ -z "$GITEA_PASS" ]; then
	echo "错误: GITEA_DB_PASSWORD 未设置" >&2
	exit 1
fi

if [ -z "$PG_CLIENT_CONTAINER" ]; then
	echo "错误: 未找到可用的 Postgres Cluster 容器，请先启动 Postgres Cluster" >&2
	exit 1
fi

sql_ident() {
	local value="$1"
	value=${value//\"/\"\"}
	printf '"%s"' "$value"
}

sql_literal() {
	local value="$1"
	value=${value//\'/\'\'}
	printf "'%s'" "$value"
}

pg_exec_super() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d postgres -v ON_ERROR_STOP=1 "$@"
}

pg_exec_gitea_db() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d "$GITEA_DB" -v ON_ERROR_STOP=1 "$@"
}

gitea_db_ident=$(sql_ident "$GITEA_DB")
gitea_db_lit=$(sql_literal "$GITEA_DB")
gitea_user_ident=$(sql_ident "$GITEA_USER")
gitea_user_lit=$(sql_literal "$GITEA_USER")
gitea_pass_lit=$(sql_literal "$GITEA_PASS")

if pg_exec_super -tAc "SELECT 1 FROM pg_roles WHERE rolname = ${gitea_user_lit}" | grep -qx '1'; then
	pg_exec_super -c "ALTER ROLE ${gitea_user_ident} WITH LOGIN PASSWORD ${gitea_pass_lit};"
else
	pg_exec_super -c "CREATE ROLE ${gitea_user_ident} WITH LOGIN PASSWORD ${gitea_pass_lit};"
fi

if pg_exec_super -tAc "SELECT 1 FROM pg_database WHERE datname = ${gitea_db_lit}" | grep -qx '1'; then
	pg_exec_super -c "ALTER DATABASE ${gitea_db_ident} OWNER TO ${gitea_user_ident};"
else
	pg_exec_super -c "CREATE DATABASE ${gitea_db_ident} OWNER ${gitea_user_ident};"
fi

pg_exec_gitea_db -c "CREATE SCHEMA IF NOT EXISTS ${gitea_user_ident};"
pg_exec_gitea_db -c "ALTER SCHEMA ${gitea_user_ident} OWNER TO ${gitea_user_ident};"
pg_exec_gitea_db -c "GRANT ALL ON SCHEMA ${gitea_user_ident} TO ${gitea_user_ident};"
pg_exec_super -c "ALTER DATABASE ${gitea_db_ident} SET search_path TO ${gitea_user_ident}, public;"
pg_exec_super -c "GRANT ALL PRIVILEGES ON DATABASE ${gitea_db_ident} TO ${gitea_user_ident};"
