#!/bin/bash
set -euo pipefail

if [ $# -eq 3 ]; then
	ACTION="$1"
	DB_NAME="$2"
	SCHEMA_NAME="$3"
elif [ $# -eq 0 ]; then
	echo "请选择 schema 操作:"
	echo "1) create"
	echo "2) delete"
	read -p "> " selection
	case "$selection" in
		1 | create)
			ACTION="create"
			;;
		2 | delete)
			ACTION="delete"
			;;
		*)
			echo "错误: 仅支持 create 或 delete" >&2
			exit 1
			;;
	esac
	read -p "请输入数据库名: " DB_NAME
	read -p "请输入 schema 名: " SCHEMA_NAME
else
	echo "用法: $0 <create|delete> <database> <schema>" >&2
	exit 1
fi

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
SUPERUSER="${PATRONI_POSTGRES_SUPERUSER}"
SUPERPASS="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}"
PG_CLIENT_CONTAINER=$(docker ps --format '{{.Names}}' | grep "^drizzlepal-postgres-cluster-18-${ENV_NAME}-node[0-9]\+$" | head -n 1)

if [ -z "$PG_CLIENT_CONTAINER" ]; then
	echo "错误: 未找到可用的 Postgres Cluster 容器，请先启动 Postgres Cluster" >&2
	exit 1
fi

MANAGER_ROLE="${DB_NAME}-manager"
USER_ROLE="${DB_NAME}-user"

sql_ident() {
	local value="$1"
	value=${value//\"/\"\"}
	printf '"%s"' "$value"
}

pg_exec_super_postgres() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d postgres -v ON_ERROR_STOP=1 "$@"
}

pg_exec_super_db() {
	docker exec -e PGPASSWORD="$SUPERPASS" -i "$PG_CLIENT_CONTAINER" \
		psql -h "$POSTGRES_HA_HOST" -p "$POSTGRES_HA_PORT" -U "$SUPERUSER" -d "$DB_NAME" -v ON_ERROR_STOP=1 "$@"
}

build_search_path() {
	local mode="$1"
	local target_schema="$2"
	local current item cleaned
	local -a items=()
	current=$(pg_exec_super_db -tAc "SHOW search_path;" | tr -d ' ')
	while IFS= read -r item; do
		cleaned=${item//\"/}
		[ -n "$cleaned" ] || continue
		[ "$cleaned" = '"$user"' ] && continue
		[ "$cleaned" = "$target_schema" ] && [ "$mode" = "delete" ] && continue
		[ "$cleaned" = "public" ] && continue
		items+=("$cleaned")
	done < <(printf '%s\n' "$current" | tr ',' '\n')

	if [ "$mode" = "create" ]; then
		local exists=0
		for item in "${items[@]}"; do
			[ "$item" = "$target_schema" ] && exists=1 && break
		done
		[ $exists -eq 0 ] && items+=("$target_schema")
	fi

	printf '%s\n' "${items[@]}" public | awk 'NF && !seen[$0]++' | while IFS= read -r item; do
		printf '%s,' "$(sql_ident "$item")"
	done | sed 's/,$//'
}

apply_search_path() {
	local search_path="$1"
	local db_ident manager_ident user_ident
	db_ident=$(sql_ident "$DB_NAME")
	manager_ident=$(sql_ident "$MANAGER_ROLE")
	user_ident=$(sql_ident "$USER_ROLE")
	pg_exec_super_postgres -c "ALTER DATABASE ${db_ident} SET search_path TO ${search_path};"
	pg_exec_super_postgres -c "ALTER ROLE ${manager_ident} SET search_path TO ${search_path};"
	pg_exec_super_postgres -c "ALTER ROLE ${user_ident} SET search_path TO ${search_path};"
}

create_schema() {
	local schema_ident manager_ident user_ident search_path
	schema_ident=$(sql_ident "$SCHEMA_NAME")
	manager_ident=$(sql_ident "$MANAGER_ROLE")
	user_ident=$(sql_ident "$USER_ROLE")
	pg_exec_super_db -c "CREATE SCHEMA IF NOT EXISTS ${schema_ident} AUTHORIZATION ${manager_ident};"
	pg_exec_super_db -c "ALTER SCHEMA ${schema_ident} OWNER TO ${manager_ident};"
	pg_exec_super_db -c "GRANT USAGE, CREATE ON SCHEMA ${schema_ident} TO ${manager_ident};"
	pg_exec_super_db -c "GRANT USAGE ON SCHEMA ${schema_ident} TO ${user_ident};"
	pg_exec_super_db -c "GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA ${schema_ident} TO ${manager_ident};"
	pg_exec_super_db -c "GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA ${schema_ident} TO ${manager_ident};"
	pg_exec_super_db -c "GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ${schema_ident} TO ${user_ident};"
	pg_exec_super_db -c "GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA ${schema_ident} TO ${user_ident};"
	pg_exec_super_db -c "ALTER DEFAULT PRIVILEGES FOR ROLE ${manager_ident} IN SCHEMA ${schema_ident} GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ${user_ident};"
	pg_exec_super_db -c "ALTER DEFAULT PRIVILEGES FOR ROLE ${manager_ident} IN SCHEMA ${schema_ident} GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO ${user_ident};"
	search_path=$(build_search_path create "$SCHEMA_NAME")
	apply_search_path "$search_path"
}

delete_schema() {
	local schema_ident search_path
	schema_ident=$(sql_ident "$SCHEMA_NAME")
	pg_exec_super_db -c "DROP SCHEMA IF EXISTS ${schema_ident} CASCADE;"
	search_path=$(build_search_path delete "$SCHEMA_NAME")
	apply_search_path "$search_path"
}

case "$ACTION" in
	create)
		create_schema
		;;
	delete)
		delete_schema
		;;
	*)
		echo "错误: 仅支持 create 或 delete" >&2
		exit 1
		;;
esac
