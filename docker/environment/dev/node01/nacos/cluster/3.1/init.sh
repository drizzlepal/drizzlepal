#!/bin/bash
set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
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

docker exec -e PGPASSWORD="$SUPERPASS" -e NACOS_PASS="$NACOS_PASS" -i "$PG_CLIENT_CONTAINER" sh -lc '
set -e
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d postgres -tAc "SELECT 1 FROM pg_roles WHERE rolname = '\''nacos'\''" | grep -q 1 || psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d postgres -c "CREATE ROLE nacos WITH LOGIN;"
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d postgres -c "ALTER ROLE nacos WITH LOGIN PASSWORD '\''${NACOS_PASS}'\'';"
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d postgres -tAc "SELECT 1 FROM pg_database WHERE datname = '\''nacos'\''" | grep -q 1 || psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d postgres -c "CREATE DATABASE nacos OWNER nacos;"
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d nacos -c "ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON TABLES TO nacos;"
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d nacos -c "ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL PRIVILEGES ON SEQUENCES TO nacos;"
psql -h'"$POSTGRES_HA_HOST"' -p'"$POSTGRES_HA_PORT"' -U '"$SUPERUSER"' -d nacos -tAc "SELECT to_regclass('\''public.config_info'\'')" | grep -q config_info
'

if ! docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" sh -lc "psql -h${POSTGRES_HA_HOST} -p${POSTGRES_HA_PORT} -U ${SUPERUSER} -d nacos -tAc \"SELECT to_regclass('public.config_info')\" | grep -q config_info"; then
	docker exec -e PGPASSWORD="$NACOS_PASS" -i "$PG_CLIENT_CONTAINER" sh -lc "psql -v ON_ERROR_STOP=1 -h${POSTGRES_HA_HOST} -p${POSTGRES_HA_PORT} -U nacos -d nacos" < "$SQL_FILE"
fi
