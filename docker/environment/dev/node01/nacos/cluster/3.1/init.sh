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
NACOS_PASS=${NACOS_DB_PASSWORD}
SQL_DIR="$HOST_DIR/../../../compose/nacos/sqls"
SQL_FILE="$SQL_DIR/nacos-data.sql"
PG_CLIENT_CONTAINER=$(docker ps --format '{{.Names}}' | grep "^drizzlepal-postgres-cluster-18-${ENV_NAME}-node[0-9]\+$" | head -n 1)

if [ -z "$PG_CLIENT_CONTAINER" ]; then
	echo "错误: 未找到可用的 Postgres Cluster 容器，请先启动 Postgres Cluster" >&2
	exit 1
fi

pg_exec_super_postgres() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d postgres -v ON_ERROR_STOP=1 "$@"
}

pg_exec_super_nacos() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d nacos -v ON_ERROR_STOP=1 "$@"
}

pg_exec_nacos() {
	docker exec -e PGPASSWORD="$NACOS_PASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U nacos -d nacos -v ON_ERROR_STOP=1 "$@"
}

if pg_exec_super_postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = 'nacos'" | grep -qx '1'; then
	pg_exec_super_postgres -c "ALTER ROLE nacos WITH LOGIN PASSWORD '${NACOS_PASS}';"
else
	pg_exec_super_postgres -c "CREATE ROLE nacos WITH LOGIN PASSWORD '${NACOS_PASS}';"
fi

if pg_exec_super_postgres -tAc "SELECT 1 FROM pg_database WHERE datname = 'nacos'" | grep -qx '1'; then
	pg_exec_super_postgres -c "ALTER DATABASE nacos OWNER TO nacos;"
else
	pg_exec_super_postgres -c "CREATE DATABASE nacos OWNER nacos;"
fi

pg_exec_super_nacos -c "ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON TABLES TO nacos;"
pg_exec_super_nacos -c "ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON SEQUENCES TO nacos;"

if ! pg_exec_super_nacos -tAc "SELECT to_regclass('public.config_info')" | grep -qx 'config_info'; then
	docker exec -e PGPASSWORD="$NACOS_PASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U nacos -d nacos -v ON_ERROR_STOP=1 < "$SQL_FILE"
fi
