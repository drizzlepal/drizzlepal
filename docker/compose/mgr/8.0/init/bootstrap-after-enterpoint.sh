#!/bin/bash
# 等正式服务器 TCP 端口就绪后执行 MGR bootstrap（仅 node01）

# 仅 node01 执行
if [ "${HOST_NO}" != "1" ]; then
	exit 0
fi

PORT="${NODE1_MYSQL_PORT}"
ROOT_PASS="${MYSQL_ROOT_PASSWORD}"

echo "[mgr-bootstrap] 等待正式服务器 TCP 就绪 (127.0.0.1:${PORT})..."
for i in $(seq 1 60); do
	if mysqladmin ping -h127.0.0.1 -P${PORT} -uroot -p"${ROOT_PASS}" --silent 2>/dev/null; then
		echo "[mgr-bootstrap] 正式服务器就绪"
		break
	fi
	echo "[mgr-bootstrap] 第 $i 次等待..."
	sleep 3
done

# 检查 MGR 是否已经在跑（防止 socket 阶段已 bootstrap 或重启时重复）
MEMBER_COUNT=$(mysql -h127.0.0.1 -P${PORT} -uroot -p"${ROOT_PASS}" -sN \
	-e "SELECT COUNT(*) FROM performance_schema.replication_group_members WHERE MEMBER_STATE='ONLINE';" 2>/dev/null || echo 0)

if [ "${MEMBER_COUNT}" -gt 0 ]; then
	echo "[mgr-bootstrap] MGR 已在运行，跳过 bootstrap"
	exit 0
fi

EXISTING_PRIMARY=""
OLD_IFS="$IFS"
IFS=','
for node_spec in ${MGR_NODE_HOSTS}; do
	IFS=':' read -r peer_no peer_name peer_real_ip peer_container_ip <<-EOF
${node_spec}
EOF
	IFS=','

	if [ "${peer_no}" = "1" ]; then
		continue
	fi

	peer_port=""
	for port_spec in $(printf '%s' "${MGR_NODE_PORTS}" | tr ',' ' '); do
		IFS=':' read -r port_no peer_mysql_port peer_mgr_port <<-EOF
${port_spec}
EOF
		if [ "${port_no}" = "${peer_no}" ]; then
			peer_port="${peer_mysql_port}"
			break
		fi
	done
	peer_host="${peer_container_ip}"

	if [ -z "${peer_host}" ] || [ -z "${peer_port}" ]; then
		continue
	fi

	peer_primary=$(mysql -h"${peer_host}" -P"${peer_port}" -uroot -p"${ROOT_PASS}" -sN \
		-e "SELECT MEMBER_HOST FROM performance_schema.replication_group_members WHERE MEMBER_ROLE='PRIMARY' AND MEMBER_STATE='ONLINE' LIMIT 1;" 2>/dev/null || true)

	if [ -n "${peer_primary}" ]; then
		EXISTING_PRIMARY="${peer_primary}"
		echo "[mgr-bootstrap] 检测到现有 Primary: ${EXISTING_PRIMARY} (${peer_host}:${peer_port})"
		break
	fi
done
IFS="$OLD_IFS"

if [ -n "${EXISTING_PRIMARY}" ]; then
	echo "[mgr-bootstrap] node01 作为普通成员重新加入 MGR..."
	mysql -h127.0.0.1 -P${PORT} -uroot -p"${ROOT_PASS}" -e "START GROUP_REPLICATION;"
else
	echo "[mgr-bootstrap] 未检测到现有组，执行 bootstrap..."
	mysql -h127.0.0.1 -P${PORT} -uroot -p"${ROOT_PASS}" <<-EOSQL
	  SET GLOBAL group_replication_bootstrap_group = ON;
	  START GROUP_REPLICATION;
	  SET GLOBAL group_replication_bootstrap_group = OFF;
EOSQL
fi

echo "[mgr-bootstrap] node1 MGR 引导完成 ✓"
