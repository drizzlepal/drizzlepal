SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $SCRIPT_DIR/../../bash/shell-common.sh
ensure_network() {
	local net_name="$1"
	local subnet="$2"
	local gateway="$3"
	if docker network inspect "$net_name" >/dev/null 2>&1; then
		echo "docker 网络 ${net_name} 子网 ${subnet} check ok"
	else
		if docker network create --driver bridge --subnet "$subnet" --gateway "$gateway" "$net_name" >/dev/null 2>&1; then
			echo "docker 网络 ${net_name} 子网 ${subnet} 初始化成功"
		else
			echo "docker 网络 ${net_name} 子网 ${subnet} 初始化失败"
		fi
	fi
}

ensure_normal_network() {
	ensure_network $NETWORK_NAME "$DOCKER_SUBNET_PREFIX.0/24" $DOCKER_SUBNET_PREFIX.1
}

get_host_ip_with_host_no() {
	local host_no="$1"
	host_no=$(expr $host_no + 100)
	echo "$DOCKER_SUBNET_PREFIX.${host_no}"
}

get_etcd_3_5_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $ETCD_3_5_PORT_BASE + $host_no)
}

get_redis_6_2_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $REDIS_6_2_PORT_BASE + $host_no)
}

get_redis_7_2_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $REDIS_7_2_PORT_BASE + $host_no)
}

get_compose_project_name() {
	PROJECT_NAME="$HOST_NAME-$(to_lower $(echo "$CONFIG_PATH" | base64))"
	echo "docker compose 项目名: $PROJECT_NAME" >&2
	echo "$PROJECT_NAME"
}
