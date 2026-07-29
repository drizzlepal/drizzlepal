#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $SCRIPT_DIR/../../../../../scripts/docker-common.sh

CONFIRMED=$1
bash $SCRIPT_DIR/docker-compose.sh config
if [[ "$CONFIRMED" != "-y" && "$CONFIRMED" != "-Y" ]]; then
	confirm_message "确定要重新加载 ProxySQL 吗？(这将会重新创建 ProxySQL 容器)" && bash $SCRIPT_DIR/docker-compose.sh down && bash $SCRIPT_DIR/docker-compose.sh up -d
else
	bash $SCRIPT_DIR/docker-compose.sh down && bash $SCRIPT_DIR/docker-compose.sh up -d
fi
