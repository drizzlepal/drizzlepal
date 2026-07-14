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
