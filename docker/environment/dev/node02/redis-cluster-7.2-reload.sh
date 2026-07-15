#!/bin/bash
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source $SCRIPT_DIR/../../../scripts/docker-common.sh

CONFIRMED=$1
bash ./redis-cluster-7.2-docker-compose.sh config
# 判断是否已确认如果CONFIRMED是-y或者-Y，则不提示直接重新加载否则提示确认
if [[ "$CONFIRMED" != "-y" && "$CONFIRMED" != "-Y" ]]; then
	confirm_message "确定要重新加载redis集群节点吗？(这将会重新创建redis节点容器)" && bash ./redis-cluster-7.2-docker-compose.sh down && bash ./redis-cluster-7.2-docker-compose.sh up -d && bash ./redis-cluster-7.2-docker-compose.sh logs -f --tail 100
else
	bash ./redis-cluster-7.2-docker-compose.sh down && bash ./redis-cluster-7.2-docker-compose.sh up -d && bash ./redis-cluster-7.2-docker-compose.sh logs -f --tail 100
fi
