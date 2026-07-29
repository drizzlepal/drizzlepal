#!/bin/bash
# =============================================================
# node1 MGR Bootstrap 脚本
# 在 docker-entrypoint-initdb.d 阶段执行
# 此时 MySQL 仅监听 socket，不监听 TCP
# =============================================================

set -e

# 仅 node01 执行
if [ "${HOST_NO}" != "1" ]; then
	echo "[mgr-bootstrap] 当前节点非 node01 (HOST_NO=${HOST_NO})，跳过"
	exit 0
fi

SOCKET="/var/run/mysqld/mysqld.sock"
ROOT_PASS="${MYSQL_ROOT_PASSWORD}"
MYSQL="mysql -S${SOCKET} -uroot -p${ROOT_PASS}"

echo "[mgr-bootstrap] 等待 node1 MySQL socket 就绪..."
for i in $(seq 1 40); do
	if mysqladmin -S${SOCKET} -uroot -p"${ROOT_PASS}" ping --silent 2>/dev/null; then
		echo "[mgr-bootstrap] node1 就绪"
		break
	fi
	echo "[mgr-bootstrap] 第 $i 次重试..."
	sleep 3
done

echo "[mgr-bootstrap] 引导 MGR 集群..."
${MYSQL} <<-EOSQL
	  SET GLOBAL super_read_only = OFF;
	  SET GLOBAL read_only = OFF;

	  SET GLOBAL group_replication_bootstrap_group = ON;
	  START GROUP_REPLICATION;
	  SET GLOBAL group_replication_bootstrap_group = OFF;
EOSQL

echo "[mgr-bootstrap] 等待 node1 加入组..."
sleep 5

${MYSQL} -e "SELECT MEMBER_ID, MEMBER_HOST, MEMBER_PORT, MEMBER_STATE, MEMBER_ROLE
             FROM performance_schema.replication_group_members;"

echo "[mgr-bootstrap] node1 MGR 引导完成 ✓"
