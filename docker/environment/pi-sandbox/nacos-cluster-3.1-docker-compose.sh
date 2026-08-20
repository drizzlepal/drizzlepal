echo "========================================================================================================================"
ENV_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $ENV_DIR/../../scripts/docker-common.sh
echo "环境目录: $ENV_DIR"
HOST_NAMES=$(list_host_names_from_hosts_file "$ENV_DIR/hosts" "" "node[0-9]*")
echo "子主机名: $HOST_NAMES"
echo "========================================================================================================================"

try_exec() {
	message="$1"
	read -p "$message [q/Q退出] " command
	if [ "$command" = "q" ] || [ "$command" = "Q" ]; then
		echo "已退出"
		exit 1
	fi

	for HOST_NAME in $HOST_NAMES; do
		HOST_DIR="$ENV_DIR/$HOST_NAME"
		echo "主机目录: $HOST_DIR"
		NACOS_PATH="$HOST_DIR/nacos/cluster/3.1"
		if [ -d "$NACOS_PATH" ]; then
			cd "$NACOS_PATH"
			echo "切换到 Nacos 目录: $NACOS_PATH"
			if [ "$command" = "init" ] || [ "$command" = "init-db" ] || [ "$command" = "init-user" ]; then
				if [ "$HOST_NAME" != "node01" ]; then
					continue
				fi
				if [ "$command" = "init" ]; then
					echo "初始化 Nacos 数据库与用户"
					./init.sh
				elif [ "$command" = "init-db" ]; then
					echo "初始化 Nacos 数据库"
					./db-init.sh
				else
					echo "初始化 Nacos 用户"
					./user-init.sh
				fi
			elif [ "$command" = "up-d" ] || [ "$command" = "start" ]; then
				echo "启动 Nacos 节点"
				./manage.sh up-d
			elif [ "$command" = "down" ] || [ "$command" = "stop" ]; then
				echo "停止 Nacos 节点"
				./manage.sh down -y
			elif [ "$command" = "logs" ]; then
				echo "查看 Nacos 节点日志"
				./manage.sh logs
			elif [ "$command" = "restart" ]; then
				echo "重启 Nacos 节点"
				./manage.sh restart
			elif [ "$command" = "reload" ]; then
				echo "重载 Nacos 节点"
				./manage.sh reload -y
			else
				echo "未知命令: $command"
				try_exec "$message"
				return 1
			fi
		else
			echo "未发现 Nacos 脚本 $NACOS_PATH"
		fi
	done
	try_exec "$message"
}

try_exec "请输入 init/init-db/init-user/up-d/start/down/stop/logs/restart/reload"
