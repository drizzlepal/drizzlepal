#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/../.." && pwd)"
OUTPUT_FILE="$ROOT_DIR/.env"
TMP_OUTPUT_FILE="$ROOT_DIR/.env.generated.tmp"
MERGED_OUTPUT_FILE="$ROOT_DIR/.env.merged.tmp"

source "$ROOT_DIR/bash/shell-common.sh"

declare -A ENV_VALUES
declare -A ENV_CATEGORY
declare -A ENV_CONFLICTS
declare -A CATEGORY_KEY_VALUES

CATEGORIES=(
  SHARED DEV ETCD POSTGRES_CLUSTER_18 POSTGRES_HA_18 GITEA MYSQL_MGR PROXYSQL_MGR NACOS
  REDIS_CLUSTER_6_2 REDIS_CLUSTER_7_2 REDIS_STANDALONE_7_2 REDIS_INSIGHT NEXUS3 MISC
)

should_skip_key() {
  case "$1" in
    HOST_NO|HOST_NAME|HOSTNAME|ENV_NAME|PROJECT_NAME|NETWORK_NAME|EXTRA_HOSTS|NODE_HOST_IP|LOCAL_IP|PATRONI_NODE_NAME|ETCD_NAME)
      return 0
      ;;
  esac
  return 1
}

normalize_value() {
  local value="$1"
  value="${value%$'\r'}"
  if [[ "$value" =~ ^".*"$ ]]; then
    value="${value:1:${#value}-2}"
  fi
  printf '%s' "$value"
}

format_value() {
  local value="$1"
  if [ -z "$value" ]; then
    printf '""'
    return
  fi
  if [[ "$value" =~ [[:space:]#] ]]; then
    value=${value//\\/\\\\}
    value=${value//"/\\"}
    printf '"%s"' "$value"
  else
    printf '%s' "$value"
  fi
}

category_from_file() {
  case "$1" in
    */docker/compose/etcd/*) printf 'ETCD' ;;
    */docker/compose/redis/cluster/6.2/*) printf 'REDIS_CLUSTER_6_2' ;;
    */docker/compose/redis/cluster/7.2/*) printf 'REDIS_CLUSTER_7_2' ;;
    */docker/compose/redis/standalone/7.2/*) printf 'REDIS_STANDALONE_7_2' ;;
    */docker/compose/redis/insight/*) printf 'REDIS_INSIGHT' ;;
    */docker/compose/postgres/cluster/18/*) printf 'POSTGRES_CLUSTER_18' ;;
    */docker/compose/postgres/ha/18/*) printf 'POSTGRES_HA_18' ;;
    */docker/compose/gitea/*) printf 'GITEA' ;;
    */docker/compose/nexus3/*) printf 'NEXUS3' ;;
    */docker/compose/mgr/8.0/proxysql/*) printf 'PROXYSQL_MGR' ;;
    */docker/compose/mgr/8.0/*) printf 'MYSQL_MGR' ;;
    */docker/compose/nacos/*) printf 'NACOS' ;;
    *) printf 'MISC' ;;
  esac
}

collect_key_value() {
  local category="$1"
  local key="$2"
  local value="$3"
  should_skip_key "$key" && return 0
  value=$(normalize_value "$value")
  CATEGORY_KEY_VALUES["$category|$key"]="$value"
  if [ -z "${ENV_VALUES[$key]+x}" ]; then
    ENV_VALUES[$key]="$value"
    ENV_CATEGORY[$key]="$category"
  elif [ "${ENV_VALUES[$key]}" != "$value" ]; then
    ENV_CONFLICTS[$key]=1
  fi
}

collect_from_env_file() {
  local file="$1"
  local category="$2"
  [ -f "$file" ] || return 0
  while IFS= read -r line; do
    [[ "$line" =~ ^[[:space:]]*# ]] && continue
    [[ "$line" =~ ^[[:space:]]*$ ]] && continue
    local key="${line%%=*}"
    local value="${line#*=}"
    case "$key" in
      *_PORT*|*PORT_*|*IP*|*_BASE|*_VIP|*_CIDR)
        continue
        ;;
    esac
    collect_key_value "$category" "$key" "$value"
  done < "$file"
}

collect_from_running_yaml() {
  local file="$1"
  local category="$2"
  awk '
    /^[[:space:]]+environment:$/ { inenv=1; next }
    inenv && /^[[:space:]]+[A-Za-z0-9_]+:/ {
      line=$0
      sub(/^[[:space:]]+/, "", line)
      key=line
      sub(/:.*/, "", key)
      val=line
      sub(/^[^:]+:[[:space:]]*/, "", val)
      print key "\t" val
      next
    }
    inenv && !/^[[:space:]]+[A-Za-z0-9_]+:/ { inenv=0 }
  ' "$file" | while IFS=$'\t' read -r key value; do
    collect_key_value "$category" "$key" "$value"
  done
}

refresh_running_compose_configs() {
  local wrapper
  shopt -s nullglob globstar
  for wrapper in "$ROOT_DIR"/docker/environment/dev/**/docker-compose.sh; do
    [ -f "$wrapper" ] || continue
    bash "$wrapper" config >/dev/null 2>&1 || true
  done
  shopt -u nullglob globstar
}

emit_category() {
  local category="$1"
  local wrote=0
  local key
  for key in $(printf '%s\n' "${!ENV_CATEGORY[@]}" | sort); do
    [ "${ENV_CATEGORY[$key]}" = "$category" ] || continue
    [ -z "${ENV_CONFLICTS[$key]+x}" ] || continue
    if [ $wrote -eq 0 ]; then
      printf '\n# %s\n' "$category" >> "$TMP_OUTPUT_FILE"
      wrote=1
    fi
    printf '%s=%s\n' "$key" "$(format_value "${ENV_VALUES[$key]}")" >> "$TMP_OUTPUT_FILE"
  done
}

emit_conflict_category() {
  local category="$1"
  local wrote=0
  local composite current_category key
  for composite in $(printf '%s\n' "${!CATEGORY_KEY_VALUES[@]}" | sort); do
    current_category="${composite%%|*}"
    key="${composite#*|}"
    [ "$current_category" = "$category" ] || continue
    [ -n "${ENV_CONFLICTS[$key]+x}" ] || continue
    if [ $wrote -eq 0 ]; then
      printf '\n# %s_CONFLICT_EXPORTS\n' "$category" >> "$TMP_OUTPUT_FILE"
      wrote=1
    fi
    printf '# original key: %s\n' "$key" >> "$TMP_OUTPUT_FILE"
    printf '%s__%s=%s\n' "$category" "$key" "$(format_value "${CATEGORY_KEY_VALUES[$composite]}")" >> "$TMP_OUTPUT_FILE"
  done
}

emit_runtime_connection_info() {
  local file="$1"
  local category="$2"
  local host_name host_ip container_ip
  host_name=$(basename "$file" | cut -d. -f3)
  host_ip=$(get_ip_by_hostname "$ROOT_DIR/docker/environment/dev/hosts" "$host_name" 2>/dev/null || true)
  container_ip=$(awk '/ipv4_address:/ {print $2; exit}' "$file")

  printf '\n# %s_%s_RUNTIME\n' "$category" "$(printf '%s' "$host_name" | tr '[:lower:]' '[:upper:]')" >> "$TMP_OUTPUT_FILE"
  [ -n "$host_name" ] && printf '%s__%s__HOST_NAME=%s\n' "$category" "$host_name" "$host_name" >> "$TMP_OUTPUT_FILE"
  [ -n "$host_ip" ] && printf '%s__%s__HOST_IP=%s\n' "$category" "$host_name" "$host_ip" >> "$TMP_OUTPUT_FILE"
  [ -n "$container_ip" ] && printf '%s__%s__CONTAINER_IP=%s\n' "$category" "$host_name" "$container_ip" >> "$TMP_OUTPUT_FILE"

  awk '/target:/ {target=$2} /published:/ {pub=$2; gsub(/"/, "", pub); print target "\t" pub}' "$file" |
  while IFS=$'\t' read -r target published; do
    printf '%s__%s__PORT_%s=%s\n' "$category" "$host_name" "$target" "$published" >> "$TMP_OUTPUT_FILE"
  done
}

emit_addr_list_for_published_regex() {
  local category="$1"
  local var_name="$2"
  local published_regex="$3"
  local scheme="${4:-}"
  local file host_name host_ip published addr_list=""
  shopt -s nullglob globstar
  for file in "$ROOT_DIR"/docker/compose/**/running.*.docker-compose.yaml; do
    [ -f "$file" ] || continue
    [ "$(category_from_file "$file")" = "$category" ] || continue
    host_name=$(basename "$file" | cut -d. -f3)
    host_ip=$(get_ip_by_hostname "$ROOT_DIR/docker/environment/dev/hosts" "$host_name" 2>/dev/null || true)
    while IFS=$'\t' read -r target published; do
      [[ "$published" =~ $published_regex ]] || continue
      [ -n "$host_ip" ] || continue
      if [ -n "$scheme" ]; then
        addr_list="${addr_list}${scheme}://${host_ip}:${published},"
      else
        addr_list="${addr_list}${host_ip}:${published},"
      fi
    done < <(awk '/target:/ {target=$2} /published:/ {pub=$2; gsub(/"/, "", pub); print target "\t" pub}' "$file")
  done
  shopt -u nullglob globstar
  addr_list=${addr_list%,}
  if [ -n "$addr_list" ]; then
    printf '\n# %s_AGGREGATES\n' "$category" >> "$TMP_OUTPUT_FILE"
    printf '%s=%s\n' "$var_name" "$addr_list" >> "$TMP_OUTPUT_FILE"
  fi
}

emit_single_addr_from_value() {
  local category="$1"
  local var_name="$2"
  local host_name="$3"
  local port_value="$4"
  local host_ip
  host_ip=$(get_ip_by_hostname "$ROOT_DIR/docker/environment/dev/hosts" "$host_name" 2>/dev/null || true)
  if [ -n "$host_ip" ] && [ -n "$port_value" ]; then
    printf '\n# %s_AGGREGATES\n' "$category" >> "$TMP_OUTPUT_FILE"
    printf '%s=%s:%s\n' "$var_name" "$host_ip" "$port_value" >> "$TMP_OUTPUT_FILE"
  fi
}

emit_cluster_aggregate_vars() {
  emit_addr_list_for_published_regex "ETCD" "ETCD_ADDRS" '^205[0-9]{2}$' "http"
  emit_addr_list_for_published_regex "ETCD" "ETCD_PEER_ADDRS" '^305[0-9]{2}$' "http"
  emit_addr_list_for_published_regex "NACOS" "NACOS_SERVER_ADDRS" '^220[0-9]{2}$'
  emit_addr_list_for_published_regex "NACOS" "NACOS_CONSOLE_ADDRS" '^240[0-9]{2}$'
  emit_addr_list_for_published_regex "NACOS" "NACOS_GRPC_ADDRS" '^230[0-9]{2}$'
  emit_addr_list_for_published_regex "NACOS" "NACOS_GRPC_TLS_ADDRS" '^250[0-9]{2}$'
  emit_addr_list_for_published_regex "NACOS" "NACOS_RAFT_ADDRS" '^260[0-9]{2}$'
  emit_addr_list_for_published_regex "MYSQL_MGR" "MYSQL_MGR_ADDRS" '^210[0-9]{2}$'
  emit_addr_list_for_published_regex "MYSQL_MGR" "MYSQL_MGR_GCS_ADDRS" '^310[0-9]{2}$'
  emit_addr_list_for_published_regex "REDIS_CLUSTER_6_2" "REDIS_6_2_ADDRS" '^200[0-9]{2}$'
  emit_addr_list_for_published_regex "REDIS_CLUSTER_6_2" "REDIS_6_2_BUS_ADDRS" '^300[0-9]{2}$'
  emit_addr_list_for_published_regex "REDIS_CLUSTER_7_2" "REDIS_7_2_ADDRS" '^400[0-9]{2}$'
  emit_addr_list_for_published_regex "REDIS_CLUSTER_7_2" "REDIS_7_2_BUS_ADDRS" '^500[0-9]{2}$'
  emit_addr_list_for_published_regex "REDIS_STANDALONE_7_2" "REDIS_7_2_STANDALONE_ADDRS" '^20098$'
  emit_addr_list_for_published_regex "POSTGRES_CLUSTER_18" "POSTGRES_CLUSTER_ADDRS" '^1000[1-5]$'
  emit_addr_list_for_published_regex "POSTGRES_CLUSTER_18" "POSTGRES_CLUSTER_PATRONI_ADDRS" '^1000[6-9]$|^10010$'

  if [ -n "${ENV_VALUES[POSTGRES_HA_PORT]+x}" ]; then
    emit_single_addr_from_value "POSTGRES_HA_18" "POSTGRES_HA_ADDR" "node01" "${ENV_VALUES[POSTGRES_HA_PORT]}"
  fi
  if [ -n "${ENV_VALUES[PROXYSQL_MGR_PORT]+x}" ]; then
    emit_single_addr_from_value "PROXYSQL_MGR" "MYSQL_MGR_PROXY_ADDR" "node01" "${ENV_VALUES[PROXYSQL_MGR_PORT]}"
  fi
  if [ -n "${ENV_VALUES[PROXYSQL_MGR_ADMIN_PORT]+x}" ]; then
    emit_single_addr_from_value "PROXYSQL_MGR" "MYSQL_MGR_PROXY_ADMIN_ADDR" "node01" "${ENV_VALUES[PROXYSQL_MGR_ADMIN_PORT]}"
  fi
}

merge_into_existing_env() {
  local existing_file="$1"
  local generated_file="$2"
  local merged_file="$3"
  declare -A GENERATED_KEYS
  local line key

  while IFS= read -r line; do
    if [[ "$line" =~ ^[A-Za-z0-9_]+[A-Za-z0-9_]*= ]]; then
      key="${line%%=*}"
      GENERATED_KEYS["$key"]=1
    fi
  done < "$generated_file"

  : > "$merged_file"

  if [ -f "$existing_file" ]; then
    while IFS= read -r line; do
      if [[ "$line" =~ ^[A-Za-z0-9_]+[A-Za-z0-9_]*= ]]; then
        key="${line%%=*}"
        if [ -n "${GENERATED_KEYS[$key]+x}" ]; then
          continue
        fi
      fi
      printf '%s\n' "$line" >> "$merged_file"
    done < "$existing_file"
  fi

  if [ -s "$merged_file" ]; then
    printf '\n' >> "$merged_file"
  fi
  cat "$generated_file" >> "$merged_file"
}

: > "$TMP_OUTPUT_FILE"
printf '# Generated by docker/scripts/export-project-env.sh\n' >> "$TMP_OUTPUT_FILE"

refresh_running_compose_configs
collect_from_env_file "$ROOT_DIR/docker/environment/.env" "SHARED"
collect_from_env_file "$ROOT_DIR/docker/environment/.env.local" "SHARED"
collect_from_env_file "$ROOT_DIR/docker/environment/dev/.env" "DEV"
collect_from_env_file "$ROOT_DIR/docker/environment/dev/.env.local" "DEV"

shopt -s nullglob globstar
for file in "$ROOT_DIR"/docker/compose/**/running.*.docker-compose.yaml; do
  [ -f "$file" ] || continue
  category=$(category_from_file "$file")
  collect_from_running_yaml "$file" "$category"
done

for category in "${CATEGORIES[@]}"; do
  emit_category "$category"
done

for file in "$ROOT_DIR"/docker/compose/**/running.*.docker-compose.yaml; do
  [ -f "$file" ] || continue
  category=$(category_from_file "$file")
  emit_runtime_connection_info "$file" "$category"
done
emit_cluster_aggregate_vars
shopt -u nullglob globstar

if [ -n "$(printf '%s\n' "${!ENV_CONFLICTS[@]-}" | sed '/^$/d')" ]; then
  for category in "${CATEGORIES[@]}"; do
    emit_conflict_category "$category"
  done
fi

merge_into_existing_env "$OUTPUT_FILE" "$TMP_OUTPUT_FILE" "$MERGED_OUTPUT_FILE"
mv "$MERGED_OUTPUT_FILE" "$OUTPUT_FILE"
rm -f "$TMP_OUTPUT_FILE"
