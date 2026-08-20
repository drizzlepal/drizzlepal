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

	if [ "$command" = "proxysql-up-d" ] || [ "$command" = "proxysql-start" ] || [ "$command" = "proxysql-down" ] || [ "$command" = "proxysql-stop" ] || [ "$command" = "proxysql-logs" ] || [ "$command" = "proxysql-restart" ] || [ "$command" = "proxysql-reload" ]; then
		HOST_NAME="node01"
		HOST_DIR="$ENV_DIR/$HOST_NAME"
		MGR_PROXYSQL_PATH="$HOST_DIR/mgr/8.0/proxysql"
		if [ -d "$MGR_PROXYSQL_PATH" ]; then
			cd "$MGR_PROXYSQL_PATH"
			if [ "$command" = "proxysql-up-d" ] || [ "$command" = "proxysql-start" ]; then
				echo "启动 ProxySQL"
				./manage.sh up-d
			elif [ "$command" = "proxysql-down" ] || [ "$command" = "proxysql-stop" ]; then
				echo "停止 ProxySQL"
				./manage.sh down -y
			elif [ "$command" = "proxysql-logs" ]; then
				echo "查看 ProxySQL 日志"
				./manage.sh logs
			elif [ "$command" = "proxysql-restart" ]; then
				echo "重启 ProxySQL"
				./manage.sh reload -y
			elif [ "$command" = "proxysql-reload" ]; then
				echo "重载 ProxySQL"
				./manage.sh reload -y
			fi
		fi
		try_exec "$message"
		return
	fi

	for HOST_NAME in $HOST_NAMES; do
		HOST_DIR="$ENV_DIR/$HOST_NAME"
		echo "主机目录: $HOST_DIR"
		MGR_PATH="$HOST_DIR/mgr/8.0"
		if [ -d "$MGR_PATH" ]; then
			cd "$MGR_PATH"
			echo "切换到 MGR 目录: $MGR_PATH"
			if [ "$command" = "init" ]; then
				if [ "$HOST_NAME" != "node01" ]; then
					continue
				fi
				echo "初始化 MGR 数据目录"
				./init.sh
			elif [ "$command" = "up-d" ] || [ "$command" = "start" ]; then
				echo "启动 MGR 节点"
				./init.sh
				./manage.sh up-d
			elif [ "$command" = "down" ] || [ "$command" = "stop" ]; then
				echo "停止 MGR 节点"
				./manage.sh down -y
			elif [ "$command" = "logs" ]; then
				echo "查看 MGR 节点日志"
				./manage.sh logs
			elif [ "$command" = "restart" ]; then
				echo "重启 MGR 节点"
				./manage.sh reload -y
			elif [ "$command" = "reload" ]; then
				echo "清理 MGR 节点"
				./manage.sh reload -y
			else
				echo "未知命令: $command"
				try_exec "$message"
				return 1
			fi
		else
			echo "未发现 MGR 脚本 $MGR_PATH"
		fi
	done
	try_exec "$message"
}

try_exec "请输入 init/up-d/start/down/stop/logs/restart/reload/proxysql-up-d/proxysql-start/proxysql-down/proxysql-stop/proxysql-logs/proxysql-restart/proxysql-reload"
