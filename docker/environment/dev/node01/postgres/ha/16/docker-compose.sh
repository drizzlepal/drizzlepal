#!/bin/bash

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
#!!!!需要根据当前脚本和主机目录实际修改!!!!!
HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
source $HOST_DIR/../../../scripts/docker-common.sh
DOCKER_SUBNET_PREFIX=133.194.7
COMPOSE_DIR="postgres/ha/16"
HOSTS_FILE=$HOST_DIR/../hosts
CONFIG_FILE="docker-compose.yaml"
prepare_common $HOST_DIR
#!!!!需要根据当前脚本和主机目录实际修改!!!!!

POSTGRES_HA_PORT=${POSTGRES_HA_PORT:-5432}
POSTGRES_HA_VIP=${POSTGRES_HA_VIP:-10.10.10.100}
POSTGRES_HA_VIP_CIDR=${POSTGRES_HA_VIP_CIDR:-24}
KEEPALIVED_AUTH_PASS=${KEEPALIVED_AUTH_PASS:-drizzlepal_pg_ha}
KEEPALIVED_VRID=${KEEPALIVED_VRID:-51}
KEEPALIVED_UNICAST_SRC_IP=$(get_ip_by_hostname $HOSTS_FILE $HOST_NAME)

if [ "$HOST_NAME" = "node01" ]; then
	KEEPALIVED_STATE=MASTER
	KEEPALIVED_PRIORITY=120
else
	KEEPALIVED_STATE=BACKUP
	KEEPALIVED_PRIORITY=100
fi

MAX_NODE_COUNT=$(max_odd $HOST_TOTAL)
echo "最大 postgres 节点数: $MAX_NODE_COUNT"

KEEPALIVED_UNICAST_PEERS=""
KEEPALIVED_UNIQUE_PEERS=""
HA_NODE_COUNT=0
for CURRENT_HOST_NAME in $HOST_NAMES; do
	if [ -d "$ENV_DIR/$CURRENT_HOST_NAME/postgres/ha/16" ]; then
		HA_NODE_COUNT=$(expr $HA_NODE_COUNT + 1)
		CURRENT_HA_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $CURRENT_HOST_NAME)
		if [ "$CURRENT_HOST_NAME" != "$HOST_NAME" ]; then
			KEEPALIVED_UNICAST_PEERS="${KEEPALIVED_UNICAST_PEERS}        ${CURRENT_HA_HOST_IP}\n"
			if [ "$CURRENT_HA_HOST_IP" != "$KEEPALIVED_UNICAST_SRC_IP" ]; then
				if ! echo "$KEEPALIVED_UNIQUE_PEERS" | grep -qF "$CURRENT_HA_HOST_IP"; then
					KEEPALIVED_UNIQUE_PEERS="${KEEPALIVED_UNIQUE_PEERS}        ${CURRENT_HA_HOST_IP}\n"
				fi
			fi
		fi
	fi
done
KEEPALIVED_UNICAST_PEERS=$(printf "%b" "$KEEPALIVED_UNICAST_PEERS")
KEEPALIVED_UNIQUE_PEERS=$(printf "%b" "$KEEPALIVED_UNIQUE_PEERS")
KEEPALIVED_USE_UNICAST=false
if [ -n "$KEEPALIVED_UNIQUE_PEERS" ]; then
	KEEPALIVED_USE_UNICAST=true
	echo "单播模式: 发现不同 IP 的 HA 节点"
else
	echo "组播模式: 所有 HA 节点共享相同 IP，降级为组播"
fi

if [ $HA_NODE_COUNT -lt 2 ]; then
	echo "警告: 当前仅发现 $HA_NODE_COUNT 个 postgres HA 节点，VIP 漂移至少需要 2 个节点" >&2
fi

HAPROXY_BACKEND_SERVERS=""
for CURRENT_HOST_NAME in $HOST_NAMES; do
	CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
	if [ $CURRENT_HOST_NO -le $MAX_NODE_COUNT ]; then
		CURRENT_HOST_IP=$(get_ip_by_hostname $HOSTS_FILE $CURRENT_HOST_NAME)
		CURRENT_POSTGRES_PORT=$(get_postgres_16_node_port_with_host_no $CURRENT_HOST_NO)
		CURRENT_PATRONI_PORT=$(get_postgres_16_node_port_with_host_no $(expr $CURRENT_HOST_NO + $MAX_NODE_COUNT))
		HAPROXY_BACKEND_SERVERS="${HAPROXY_BACKEND_SERVERS}    server ${CURRENT_HOST_NAME} ${CURRENT_HOST_IP}:${CURRENT_POSTGRES_PORT} check port ${CURRENT_PATRONI_PORT} inter 2s fall 3 rise 2\n"
	fi
done
HAPROXY_BACKEND_SERVERS=$(printf "%b" "$HAPROXY_BACKEND_SERVERS")

HAPROXY_CONFIG_FILE=haproxy.$ENV_NAME.$HOST_NAME.cfg
KEEPALIVED_ASSETS_DIR=$CONFIG_DIR/keepalived/$HOST_NAME
KEEPALIVED_CFG_PATH=$KEEPALIVED_ASSETS_DIR/keepalived.conf
HAPROXY_CFG_PATH=$CONFIG_DIR/$HAPROXY_CONFIG_FILE
render_haproxy_template() {
	TEMPLATE_PATH="$1"
	OUTPUT_PATH="$2"
	awk \
		-v postgres_ha_port="$POSTGRES_HA_PORT" \
		-v postgres_ha_vip="$POSTGRES_HA_VIP" \
		-v postgres_ha_vip_cidr="$POSTGRES_HA_VIP_CIDR" \
		-v keepalived_interface="$KEEPALIVED_INTERFACE" \
		-v keepalived_auth_pass="$KEEPALIVED_AUTH_PASS" \
		-v keepalived_vrid="$KEEPALIVED_VRID" \
		-v keepalived_state="$KEEPALIVED_STATE" \
		-v keepalived_priority="$KEEPALIVED_PRIORITY" \
		-v haproxy_backend_servers="$HAPROXY_BACKEND_SERVERS" \
		'{
			gsub(/\$\{POSTGRES_HA_PORT\}/, postgres_ha_port)
			gsub(/\$\{POSTGRES_HA_VIP\}/, postgres_ha_vip)
			gsub(/\$\{POSTGRES_HA_VIP_CIDR\}/, postgres_ha_vip_cidr)
			gsub(/\$\{KEEPALIVED_INTERFACE\}/, keepalived_interface)
			gsub(/\$\{KEEPALIVED_AUTH_PASS\}/, keepalived_auth_pass)
			gsub(/\$\{KEEPALIVED_VRID\}/, keepalived_vrid)
			gsub(/\$\{KEEPALIVED_STATE\}/, keepalived_state)
			gsub(/\$\{KEEPALIVED_PRIORITY\}/, keepalived_priority)
			if ($0 ~ /\$\{HAPROXY_BACKEND_SERVERS\}/) {
				printf "%s", haproxy_backend_servers
			} else {
				print
			}
		}' "$TEMPLATE_PATH" >"$OUTPUT_PATH"
	printf '\n' >>"$OUTPUT_PATH"
}
render_keepalived_config() {
	{
		printf 'vrrp_script chk_haproxy {\n'
		printf '    script "/check_haproxy.sh"\n'
		printf '    interval 2\n'
		printf '    weight 10\n'
		printf '    fall 2\n'
		printf '    rise 2\n'
		printf '}\n\n'
		printf 'vrrp_instance VI_POSTGRES_16 {\n'
		printf '    state %s\n' "$KEEPALIVED_STATE"
		printf '    interface %s\n' "$KEEPALIVED_INTERFACE"
		printf '    virtual_router_id %s\n' "$KEEPALIVED_VRID"
		printf '    priority %s\n' "$KEEPALIVED_PRIORITY"
		printf '    advert_int 1\n\n'
		if [ "$KEEPALIVED_USE_UNICAST" = true ]; then
			printf '    unicast_src_ip %s\n' "$KEEPALIVED_UNICAST_SRC_IP"
			printf '    unicast_peer {\n'
			printf '%s' "$KEEPALIVED_UNIQUE_PEERS"
			printf '    }\n\n'
		fi
		printf '    authentication {\n'
		printf '        auth_type PASS\n'
		printf '        auth_pass %s\n' "$KEEPALIVED_AUTH_PASS"
		printf '    }\n\n'
		printf '    virtual_ipaddress {\n'
		printf '        %s/%s\n' "$POSTGRES_HA_VIP" "$POSTGRES_HA_VIP_CIDR"
		printf '    }\n\n'
		printf '    track_script {\n'
		printf '        chk_haproxy\n'
		printf '    }\n'
		printf '}\n'
		printf '\n'
	} >"$KEEPALIVED_CFG_PATH"
}
render_haproxy_template "$CONFIG_DIR/haproxy.cfg.template" "$HAPROXY_CFG_PATH"
render_keepalived_config

docker_compose() {
	PROJECT_NAME=$PROJECT_NAME \
		ENV_NAME=$ENV_NAME \
		HOST_NAME=$HOST_NAME \
		POSTGRES_HA_PORT=$POSTGRES_HA_PORT \
		HAPROXY_CONFIG_FILE=$HAPROXY_CONFIG_FILE \
		docker compose \
		-p $DOCKER_COMPOSE_PROJECT_NAME \
		-f $COMPILATION_CONFIG_PATH \
		--env-file $COMMON_DIR/.env \
		--env-file $COMMON_DIR/.env.local \
		--env-file $ENV_DIR/.env \
		--env-file $ENV_DIR/.env.local \
		"$@"
}

docker_compose config >$RUNNING_CONFIG_PATH

docker_compose $@
