#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $SCRIPT_DIR/../../../../../../scripts/docker-common.sh

CONFIRMED=$1
bash $SCRIPT_DIR/docker-compose.sh config
if [[ "$CONFIRMED" != "-y" && "$CONFIRMED" != "-Y" ]]; then
	confirm_message "确定要删除 postgres HA 节点吗？(这将会删除代理容器)" && bash $SCRIPT_DIR/docker-compose.sh down
else
	bash $SCRIPT_DIR/docker-compose.sh down
fi
