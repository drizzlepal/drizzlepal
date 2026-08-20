DOCKER_COMMON_SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
echo "加载 通用 脚本..."
source $DOCKER_COMMON_SCRIPT_DIR/../../bash/shell-common.sh
echo "加载 静态 IP 脚本..."
source $DOCKER_COMMON_SCRIPT_DIR/../../bash/setup-static-ip.sh
# 提前加载环境 .env(common 先于 env-specific, env 覆盖 common),
# 使 DOCKER_NETWORK_BASE 等在组件脚本计算 DOCKER_SUBNET_PREFIX 之前即可生效。
_dk_caller="${BASH_SOURCE[1]:-$0}"
_dk_path="$(cd "$(dirname "$_dk_caller")" && pwd)"
_dk_env=""
_dk_common=""
while [ "$_dk_path" != "/" ]; do
	_dk_parent="$(dirname "$_dk_path")"
	if [ "$(basename "$_dk_parent")" = "environment" ]; then
		_dk_env="$_dk_path"
		_dk_common="$_dk_parent"
		break
	fi
	_dk_path="$_dk_parent"
done
if [ -n "$_dk_env" ]; then
	# common 先于 env-specific 加载, env-specific 覆盖 common(如 DOCKER_NETWORK_BASE)
	for _dk_d in "$_dk_common" "$_dk_env"; do
		[ -f "$_dk_d/.env" ] && source "$_dk_d/.env"
		[ -f "$_dk_d/.env.local" ] && source "$_dk_d/.env.local"
	done
fi
unset _dk_caller _dk_path _dk_env _dk_common _dk_parent _dk_d
# 多 WSL 镜像(mirrored)网络实例隔离: 各实例使用不同的网络基址,
# 避免 Windows 宿主机路由表出现重复网段, 导致流量被导到错误实例。
# 默认 133.194; 第二个 WSL 实例请在 shell 中 export DOCKER_NETWORK_BASE=133.195 (或任意不冲突的 /16)。
DOCKER_NETWORK_BASE="${DOCKER_NETWORK_BASE:-133.194}"
# 清理与目标子网冲突的孤儿网桥。
# 某些操作后 docker 会残留未被任何 docker network 接管、且处于 DOWN / 无容器接入的桥，
# 它们若与组件子网（如 133.194.2.0/24）重复，会导致内核路由指向死桥，
# 进而使宿主机通过 10.10.10.1 等暴露端口访问容器时出现 “No route to host” / 连接被拒。
# 仅当同时满足“非 docker 接管 + 接口 DOWN + 无 veth 接入”三项时才删除，确保不影响运行中的网络。
prune_orphan_bridges_on_subnet() {
	local subnet="$1"
	local target_net="${subnet%/*}"; target_net="${target_net%.*}"
	local owned
	owned=$(docker network ls -q 2>/dev/null | while read id; do echo "br-${id:0:12}"; done)
	ip -o -4 addr show 2>/dev/null | awk -v tgt="$target_net" '$2 ~ /br-/ {
		split($4, a, "/"); net=a[1]; sub(/\.[0-9]+$/, "", net);
		if (net == tgt) print $2
	}' | while read br; do
		echo "$owned" | grep -qx "$br" && continue
		[ "$(bridge link 2>/dev/null | grep -c "$br")" != "0" ] && continue
		ip -o link show "$br" 2>/dev/null | grep -q 'state DOWN' || continue
		echo "清理孤儿网桥 $br (子网 $subnet 冲突)"
		ip link delete "$br" 2>/dev/null || true
	done
}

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
	prune_orphan_bridges_on_subnet "$subnet"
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

get_postgres_18_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $POSTGRES_18_PORT_BASE + $host_no)
}

get_gitea_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $GITEA_PORT_BASE + $host_no)
}

get_mgr_8_0_mysql_port_with_host_no() {
	local host_no="$1"
	echo $(expr $MYSQL_MGR_PORT_BASE + $host_no)
}

get_mgr_8_0_mgr_port_with_host_no() {
	local host_no="$1"
	echo $(expr $MYSQL_MGR_INTERNAL_PORT_BASE + $host_no)
}

get_nacos_3_1_port_with_host_no() {
	local host_no="$1"
	echo $((NACOS_3_1_PORT_BASE + host_no))
}

get_nacos_3_1_console_port_with_host_no() {
	local host_no="$1"
	echo $((NACOS_3_1_CONSOLE_PORT_BASE + host_no))
}

get_nacos_3_1_grpc_port_with_host_no() {
	local host_no="$1"
	echo $((NACOS_3_1_GRPC_PORT_BASE + host_no))
}

get_nacos_3_1_grpc_tls_port_with_host_no() {
	local host_no="$1"
	echo $((NACOS_3_1_GRPC_TLS_PORT_BASE + host_no))
}

get_nacos_3_1_raft_port_with_host_no() {
	local host_no="$1"
	echo $((NACOS_3_1_RAFT_PORT_BASE + host_no))
}

get_elasticsearch_8_15_node_port_with_host_no() {
	local host_no="$1"
	echo $(expr $ELASTICSEARCH_8_15_PORT_BASE + $host_no)
}

get_minio_api_port_with_host_no() {
	local host_no="$1"
	echo $(expr $MINIO_API_PORT_BASE + $host_no)
}

get_minio_console_port_with_host_no() {
	local host_no="$1"
	echo $(expr $MINIO_CONSOLE_PORT_BASE + $host_no)
}

get_compose_project_name() {
	PROJECT_NAME="$HOST_NAME-$(to_lower $(echo "$CONFIG_PATH" | base64))"
	echo "docker compose 项目名: $PROJECT_NAME" >&2
	echo "$PROJECT_NAME"
}

prepare_common() {
	HOST_DIR=$1
	echo "========================================================================================================================"
	echo "主机目录: $HOST_DIR"
	COMMON_DIR="$(dirname "$(dirname "$HOST_DIR")")"
	load_path_env_file $COMMON_DIR
	ENV_DIR="$(dirname "$HOST_DIR")"
	load_path_env_file $ENV_DIR
	echo "环境目录: $ENV_DIR"
	ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
	echo "环境名: $ENV_NAME"
	HOST_NAME_PATTERN="${HOST_NAME_PATTERN:-node[0-9]*}"
	HOST_NAMES=$(list_host_names_from_hosts_file "$HOSTS_FILE" "" "$HOST_NAME_PATTERN")
	echo "子主机列表: $HOST_NAMES"
	HOST_NAME="$(basename "$HOST_DIR")"
	echo "主机名: $HOST_NAME"
	HOST_NO=$(extract_trailing_number $HOST_NAME)
	echo "主机编号: $HOST_NO"
	arr=($HOST_NAMES)
	HOST_TOTAL=${#arr[@]}
	echo "主机总数: $HOST_TOTAL"
	REAL_HOSTS=$(hosts_to_compose $HOSTS_FILE)
	echo "主机文件: 
$REAL_HOSTS"
	EXTRA_HOSTS="$REAL_HOSTS
"
	for CURRENT_HOST_NAME in $HOST_NAMES; do
		CURRENT_HOST_NO=$(extract_trailing_number $CURRENT_HOST_NAME)
		CURRENT_HOST_IP=$(get_host_ip_with_host_no $CURRENT_HOST_NO)
		KEY_VALUE=$'"'$CURRENT_HOST_NAME-contained:$CURRENT_HOST_IP$'"'
		EXTRA_HOSTS="$EXTRA_HOSTS    - $KEY_VALUE"$'\n'
	done
	echo "EXTRA_HOSTS: 
$EXTRA_HOSTS"
	CONFIG_DIR="$(cd "$HOST_DIR/../../../compose/$COMPOSE_DIR" && pwd)"
	echo "配置数据目录：$CONFIG_DIR"
	CONFIG_PATH="$CONFIG_DIR/$CONFIG_FILE"
	COMPILATION_CONFIG_FILE=compilation.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
	COMPILATION_CONFIG_PATH="$CONFIG_DIR/$COMPILATION_CONFIG_FILE"
	RUNNING_CONFIG_FILE=running.$ENV_NAME.$HOST_NAME.$CONFIG_FILE""
	RUNNING_CONFIG_PATH="$CONFIG_DIR/$RUNNING_CONFIG_FILE"
	awk -v repl="$EXTRA_HOSTS" '
/EXTRA_HOSTS/{print repl; next}
{print}
' $CONFIG_PATH >$COMPILATION_CONFIG_PATH
	echo "配置文件路径: $COMPILATION_CONFIG_PATH"
	PROJECT_NAME="${COMPOSE_DIR//\//-}"
	PROJECT_NAME="${PROJECT_NAME//./-}"
	echo "项目名: $PROJECT_NAME"
	DOCKER_COMPOSE_PROJECT_NAME=$HOST_NAME-$PROJECT_NAME
	echo "docker compose 项目名: $DOCKER_COMPOSE_PROJECT_NAME"
	NETWORK_NAME=drizzlepal-$ENV_NAME-$PROJECT_NAME
	ensure_normal_network
	NODE_HOST_IP=$(get_host_ip_with_host_no $HOST_NO)
	echo "当前节点 IP: $NODE_HOST_IP"
	echo "========================================================================================================================"
}
