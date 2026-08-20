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
		ETCD_CLUSTER_PATH="$HOST_DIR/etcd/3.5"
		if [ -d "$ETCD_CLUSTER_PATH" ]; then
			cd "$ETCD_CLUSTER_PATH"
			echo "切换到 Etcd 集群目录: $ETCD_CLUSTER_PATH"
			if [ "$command" = "up-d" ] || [ "$command" = "start" ]; then
				echo "启动 Etcd 集群"
				./manage.sh up-d
			elif [ "$command" = "init" ]; then
				echo "初始化 Etcd 集群认证"
				./init.sh
			elif [ "$command" = "down" ] || [ "$command" = "stop" ]; then
				echo "停止 Etcd 集群"
				./manage.sh down -y
			elif [ "$command" = "logs" ]; then
				echo "查看 Etcd 集群日志"
				./manage.sh logs
			elif [ "$command" = "restart" ]; then
				echo "重启 Etcd 集群"
				./manage.sh restart
			elif [ "$command" = "reload" ]; then
				echo "清理 Etcd 集群"
				./manage.sh reload -y
			else
				echo "未知命令: $command"
				try_exec "$message"
				return 1
			fi
		else
			echo "未发现 etcd 集群初始化脚本$ETCD_CLUSTER_PATH"
			try_exec "$message"
			return 1
		fi
	done
	try_exec "$message"
}

try_exec "请输入 init/up-d/start/down/stop/logs/restart/reload"
