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
COMPONENT_NAME="Elasticsearch 节点"
CONFIRM_DOWN_MESSAGE="确定要停止 Elasticsearch 节点吗？(这将会删除 Elasticsearch 节点容器)"
CONFIRM_RELOAD_MESSAGE="确定要重新加载 Elasticsearch 节点吗？(这将会重新创建 Elasticsearch 节点容器)"

component_prepare_up() {
	local current_value
	current_value="$(sysctl -n vm.max_map_count 2>/dev/null || true)"
	if [ "$current_value" = "262144" ]; then
		echo "vm.max_map_count 已满足要求: $current_value"
		return 0
	fi

	echo "设置 vm.max_map_count=262144"
	if sysctl -w vm.max_map_count=262144; then
		return 0
	fi

	echo "错误: 无法设置 vm.max_map_count，请手动执行: sudo sysctl -w vm.max_map_count=262144" >&2
	return 1
}

component_manage_main "$@"
