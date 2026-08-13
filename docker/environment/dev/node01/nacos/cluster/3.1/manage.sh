#!/bin/bash
set -e
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SEARCH_DIR="$SCRIPT_DIR"
while [ "$SEARCH_DIR" != "/" ]; do
  if [ -f "$SEARCH_DIR/docker/scripts/component-manage.sh" ]; then
    source "$SEARCH_DIR/docker/scripts/component-manage.sh"
    break
  fi
  SEARCH_DIR="$(dirname "$SEARCH_DIR")"
done
if [ -z "${_COMPONENT_MANAGE_SOURCED:-}" ]; then
  echo "错误: 找不到 docker/scripts/component-manage.sh" >&2
  exit 1
fi
COMPONENT_NAME="Nacos 集群节点"
CONFIRM_DOWN_MESSAGE="确定要停止 Nacos 集群节点吗？(这将会删除 Nacos 节点容器)"
CONFIRM_RELOAD_MESSAGE="确定要重新加载 Nacos 集群节点吗？(这将会重新创建 Nacos 节点容器)"
component_prepare_up() {
	HOST_DIR="$(dirname $(dirname $(dirname "$SCRIPT_DIR")))"
	ENV_NAME="$(basename "$(dirname "$HOST_DIR")")"
	HOST_NAME="$(basename "$HOST_DIR")"
	COMPOSE_DIR="nacos/cluster/3.1"
	DATA_DIR="$HOST_DIR/../../../compose/$COMPOSE_DIR/temp_data/$ENV_NAME/$HOST_NAME/logs"
	mkdir -p "$DATA_DIR"
	bash "$SCRIPT_DIR/db-init.sh"
}

component_finish_up() {
	bash "$SCRIPT_DIR/user-init.sh"
}
component_manage_main "$@"
