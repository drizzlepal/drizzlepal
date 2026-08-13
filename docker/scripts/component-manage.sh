#!/bin/bash

COMPONENT_MANAGE_SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$COMPONENT_MANAGE_SCRIPT_DIR/docker-common.sh"
_COMPONENT_MANAGE_SOURCED=1

component_prepare_up() {
	:
}

component_finish_up() {
	:
}

component_run_config() {
	bash "$SCRIPT_DIR/docker-compose.sh" config
}

component_confirm_or_run() {
	local confirmed="$1"
	local message="$2"
	shift 2
	if [[ "$confirmed" != "-y" && "$confirmed" != "-Y" ]]; then
		confirm_message "$message" && "$@"
	else
		"$@"
	fi
}

component_action_up_d() {
	component_prepare_up
	component_run_config
	bash "$SCRIPT_DIR/docker-compose.sh" up -d
	bash "$COMPONENT_MANAGE_SCRIPT_DIR/export-project-env.sh"
	component_finish_up
}

component_action_down() {
	local confirmed="$1"
	component_run_config
	component_confirm_or_run "$confirmed" "$CONFIRM_DOWN_MESSAGE" bash "$SCRIPT_DIR/docker-compose.sh" down
}

component_action_logs() {
	component_run_config
	bash "$SCRIPT_DIR/docker-compose.sh" logs -f --tail 100
}

component_action_restart() {
	component_run_config
	bash "$SCRIPT_DIR/docker-compose.sh" restart
}

component_action_reload() {
	local confirmed="$1"
	component_run_config
	component_confirm_or_run "$confirmed" "$CONFIRM_RELOAD_MESSAGE" bash -lc "bash \"$SCRIPT_DIR/docker-compose.sh\" down && bash \"$SCRIPT_DIR/docker-compose.sh\" up -d"
	bash "$COMPONENT_MANAGE_SCRIPT_DIR/export-project-env.sh"
	component_finish_up
}

component_action_env() {
	bash "$COMPONENT_MANAGE_SCRIPT_DIR/export-project-env.sh"
}

component_dispatch_action() {
	local action="$1"
	shift || true
	case "$action" in
	up-d | start)
		component_action_up_d "$@"
		;;
	down | stop)
		component_action_down "$@"
		;;
	logs)
		component_action_logs "$@"
		;;
	restart)
		component_action_restart "$@"
		;;
	reload)
		component_action_reload "$@"
		;;
	env)
		component_action_env "$@"
		;;
	*)
		echo "未知命令: $action" >&2
		return 1
		;;
	esac
}

component_interactive_menu() {
	while true; do
		echo "请选择 ${COMPONENT_NAME} 操作:"
		echo "1) up-d/start"
		echo "2) down/stop"
		echo "3) logs"
		echo "4) restart"
		echo "5) reload"
		echo "6) env"
		echo "q) quit"
		read -p "> " selection
		case "$selection" in
		1 | up-d | start)
			component_action_up_d
			;;
		2 | down | stop)
			component_action_down
			;;
		3 | logs)
			component_action_logs
			;;
		4 | restart)
			component_action_restart
			;;
		5 | reload)
			component_action_reload
			;;
		6 | env)
			component_action_env
			;;
		q | Q | quit)
			return 0
			;;
		*)
			echo "无效选择: $selection"
			;;
		esac
	done
}

component_manage_main() {
	COMPONENT_NAME="${COMPONENT_NAME:-组件}"
	CONFIRM_DOWN_MESSAGE="${CONFIRM_DOWN_MESSAGE:-确定要停止 ${COMPONENT_NAME} 吗？(这将会删除相关容器)}"
	CONFIRM_RELOAD_MESSAGE="${CONFIRM_RELOAD_MESSAGE:-确定要重新加载 ${COMPONENT_NAME} 吗？(这将会重新创建相关容器)}"

	if [ $# -eq 0 ]; then
		component_interactive_menu
	else
		component_dispatch_action "$@"
	fi
}
