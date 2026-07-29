#!/bin/bash
# =============================================================
# node2~node5 MGR Join（TCP 阶段）
# 等本节点和 Primary 就绪后加入 MGR 集群
# =============================================================

# 仅 node2~node5 执行
if [ "${HOST_NO}" = "1" ]; then
	exit 0
fi

NODE_PORT_VAR="NODE${HOST_NO}_MYSQL_PORT"
NODE_PORT="${!NODE_PORT_VAR}"
PRIMARY_PORT="${NODE1_MYSQL_PORT}"
PRIMARY_HOST="${NODE1_HOST_IP}"
ROOT_PASS="${MYSQL_ROOT_PASSWORD}"

echo "[mgr-join] 等待本节点 TCP 就绪 (127.0.0.1:${NODE_PORT}, HOST_NO=${HOST_NO})..."
for i in $(seq 1 60); do
	if mysqladmin ping -h127.0.0.1 -P"${NODE_PORT}" -uroot -p"${ROOT_PASS}" --silent 2>/dev/null; then
		echo "[mgr-join] 本节点就绪"
		break
	fi
	echo "[mgr-join] 第 $i 次等待..."
	sleep 3
done

echo "[mgr-join] 等待 Primary (${PRIMARY_HOST}:${PRIMARY_PORT}) MGR 就绪..."
for i in $(seq 1 60); do
	STATUS=$(mysql -h"${PRIMARY_HOST}" -P"${PRIMARY_PORT}" -uroot -p"${ROOT_PASS}" \
		-sN -e "SELECT MEMBER_STATE FROM performance_schema.replication_group_members WHERE MEMBER_ROLE='PRIMARY' LIMIT 1;" 2>/dev/null || echo "")
	if [ "$STATUS" = "ONLINE" ]; then
		echo "[mgr-join] Primary 已在线"
		break
	fi
	echo "[mgr-join] Primary 尚未就绪（状态: ${STATUS}），第 $i 次重试..."
	sleep 5
done

MEMBER_COUNT=$(mysql -h127.0.0.1 -P"${NODE_PORT}" -uroot -p"${ROOT_PASS}" -sN \
	-e "SELECT COUNT(*) FROM performance_schema.replication_group_members WHERE MEMBER_STATE='ONLINE';" 2>/dev/null || echo 0)

if [ "${MEMBER_COUNT}" -gt 0 ]; then
	echo "[mgr-join] 本节点已在 MGR 集群中，跳过加入"
	exit 0
fi

echo "[mgr-join] 清除本地 GTID，使本地 GTID 集与 Primary 匹配..."
mysql -h127.0.0.1 -P"${NODE_PORT}" -uroot -p"${ROOT_PASS}" <<-EOSQL
	  RESET MASTER;
	  SET GLOBAL gtid_purged = '';
EOSQL

echo "[mgr-join] 加入 MGR 集群..."
mysql -h127.0.0.1 -P"${NODE_PORT}" -uroot -p"${ROOT_PASS}" <<-EOSQL
	  START GROUP_REPLICATION;
EOSQL

echo "[mgr-join] 等待节点同步..."
sleep 8

mysql -h127.0.0.1 -P"${NODE_PORT}" -uroot -p"${ROOT_PASS}" \
	-e "SELECT MEMBER_ID, MEMBER_HOST, MEMBER_PORT, MEMBER_STATE, MEMBER_ROLE
      FROM performance_schema.replication_group_members;"

echo "[mgr-join] 节点 (port=${NODE_PORT}, HOST_NO=${HOST_NO}) 加入 MGR 集群完成"
