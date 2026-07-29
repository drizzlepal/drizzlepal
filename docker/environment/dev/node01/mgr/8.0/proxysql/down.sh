#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $SCRIPT_DIR/../../../../../scripts/docker-common.sh

CONFIRMED=$1
bash $SCRIPT_DIR/docker-compose.sh config
# 判断是否已确认如果CONFIRMED是-y或者-Y，则不提示直接重新加载否则提示确认
if [[ "$CONFIRMED" != "-y" && "$CONFIRMED" != "-Y" ]]; then
	confirm_message "确定要删除 ProxySQL 节点吗？(这将会删除 ProxySQL 节点容器)" && bash $SCRIPT_DIR/docker-compose.sh down
else
	bash $SCRIPT_DIR/docker-compose.sh down
fi
