#!/bin/bash
# post_init.sh - run after init.sql for the first leader bootstrap
set -euo pipefail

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

psql_super() {
	PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" \
		psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -v ON_ERROR_STOP=1 "$@"
}

psql_env_db() {
	local db_name="$1"
	shift
	PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" \
		psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d "$db_name" -v ON_ERROR_STOP=1 "$@"
}

load_domains() {
	local raw_domains="${DOMAINS_WITH_ENV:-auth,schedule,tag,content}"
	printf '%s\n' "$raw_domains" | tr ',[:space:]' '\n' | awk 'NF && !seen[$0]++'
}

domains_search_path() {
	local domains=()
	local domain
	while IFS= read -r domain; do
		[ -n "$domain" ] || continue
		domains+=("$(sql_ident "$domain")")
	done < <(load_domains)
	local IFS=,
	printf '%s' "${domains[*]}"
}

ensure_role() {
	local role_name="$1"
	local role_password="$2"
	local role_ident role_lit
	role_ident=$(sql_ident "$role_name")
	role_lit=$(sql_literal "$role_name")
	if psql_super -tAc "SELECT 1 FROM pg_roles WHERE rolname = ${role_lit}" | grep -qx '1'; then
		psql_super -c "ALTER ROLE ${role_ident} WITH LOGIN PASSWORD $(sql_literal "$role_password");"
	else
		psql_super -c "CREATE ROLE ${role_ident} WITH LOGIN PASSWORD $(sql_literal "$role_password");"
	fi
}

ensure_database() {
	local db_name="$1"
	local manager_role="$2"
	local user_role="$3"
	local db_ident db_lit manager_ident user_ident search_path
	db_ident=$(sql_ident "$db_name")
	db_lit=$(sql_literal "$db_name")
	manager_ident=$(sql_ident "$manager_role")
	user_ident=$(sql_ident "$user_role")
	search_path=$(domains_search_path)

	if psql_super -tAc "SELECT 1 FROM pg_database WHERE datname = ${db_lit}" | grep -qx '1'; then
		psql_super -c "ALTER DATABASE ${db_ident} OWNER TO ${manager_ident};"
	else
		psql_super -c "CREATE DATABASE ${db_ident} OWNER ${manager_ident};"
	fi

	psql_super -c "GRANT ALL PRIVILEGES ON DATABASE ${db_ident} TO ${manager_ident};"
	psql_super -c "GRANT CONNECT ON DATABASE ${db_ident} TO ${user_ident};"
	psql_super -c "ALTER DATABASE ${db_ident} SET search_path TO ${search_path}, public;"
	psql_super -c "ALTER ROLE ${manager_ident} SET search_path TO ${search_path}, public;"
	psql_super -c "ALTER ROLE ${user_ident} SET search_path TO ${search_path}, public;"
}

ensure_schema_grants() {
	local db_name="$1"
	local manager_role="$2"
	local user_role="$3"
	local manager_ident user_ident schema_ident domain
	manager_ident=$(sql_ident "$manager_role")
	user_ident=$(sql_ident "$user_role")

	while IFS= read -r domain; do
		[ -n "$domain" ] || continue
		schema_ident=$(sql_ident "$domain")
		psql_env_db "$db_name" -c "CREATE SCHEMA IF NOT EXISTS ${schema_ident} AUTHORIZATION ${manager_ident};"
		psql_env_db "$db_name" -c "ALTER SCHEMA ${schema_ident} OWNER TO ${manager_ident};"
		psql_env_db "$db_name" -c "GRANT USAGE, CREATE ON SCHEMA ${schema_ident} TO ${manager_ident};"
		psql_env_db "$db_name" -c "GRANT USAGE ON SCHEMA ${schema_ident} TO ${user_ident};"
		psql_env_db "$db_name" -c "GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA ${schema_ident} TO ${manager_ident};"
		psql_env_db "$db_name" -c "GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA ${schema_ident} TO ${manager_ident};"
		psql_env_db "$db_name" -c "GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA ${schema_ident} TO ${user_ident};"
		psql_env_db "$db_name" -c "GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA ${schema_ident} TO ${user_ident};"
		psql_env_db "$db_name" -c "ALTER DEFAULT PRIVILEGES FOR ROLE ${manager_ident} IN SCHEMA ${schema_ident} GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ${user_ident};"
		psql_env_db "$db_name" -c "ALTER DEFAULT PRIVILEGES FOR ROLE ${manager_ident} IN SCHEMA ${schema_ident} GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO ${user_ident};"
	done < <(load_domains)
}

setup_environment_database() {
	local db_name="${ENV_NAME}"
	local manager_role="${db_name}-manager"
	local user_role="${db_name}-user"
	local manager_password="${POSTGRES_DOMAIN_MANAGER_PASSWORD:-}"
	local user_password="${POSTGRES_DOMAIN_USER_PASSWORD:-}"

	if [ -z "$manager_password" ] || [ -z "$user_password" ]; then
		echo "错误: POSTGRES_DOMAIN_MANAGER_PASSWORD / POSTGRES_DOMAIN_USER_PASSWORD 未设置" >&2
		exit 1
	fi

	echo "初始化环境数据库: ${db_name}"
	echo "初始化角色: ${manager_role}, ${user_role}"
	ensure_role "$manager_role" "$manager_password"
	ensure_role "$user_role" "$user_password"
	ensure_database "$db_name" "$manager_role" "$user_role"
	ensure_schema_grants "$db_name" "$manager_role" "$user_role"
}

setup_environment_database
