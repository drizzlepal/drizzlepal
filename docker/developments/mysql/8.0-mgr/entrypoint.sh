#!/usr/bin/env bash
set -euo pipefail

: "${NODE_INDEX:?NODE_INDEX required}"
: "${MYSQL_PORT:?MYSQL_PORT required}"
: "${MYSQL_XPORT:?MYSQL_XPORT required}"
: "${MYSQL_COMM_PORT:?MYSQL_COMM_PORT required}"
: "${DEV_HOST_IP:?DEV_HOST_IP required}"

SEEDS="${DEV_HOST_IP}:${MYSQL_MGR_NODE1_COMM_PORT},${DEV_HOST_IP}:${MYSQL_MGR_NODE2_COMM_PORT},${DEV_HOST_IP}:${MYSQL_MGR_NODE3_COMM_PORT}"

sed -e "s/__SERVER_ID__/${NODE_INDEX}/g" \
    -e "s/__PORT__/${MYSQL_PORT}/g" \
    -e "s/__XPORT__/${MYSQL_XPORT}/g" \
    -e "s/__HOST__/${DEV_HOST_IP}/g" \
    -e "s/__COMM_PORT__/${MYSQL_COMM_PORT}/g" \
    -e "s/__SEEDS__/${SEEDS}/g" \
    /etc/mysql/my.cnf.tpl > /etc/mysql/my.cnf

# 后台启动官方 entrypoint(mysqld 前台运行于子进程中)
/usr/local/bin/docker-entrypoint.sh mysqld &
CHILD=$!

term() { kill -TERM "$CHILD" 2>/dev/null || true; wait "$CHILD" 2>/dev/null || true; exit 0; }
trap term TERM INT

MROOT="mysql -uroot -p${MYSQL_ROOT_PASSWORD} --connect-timeout=3"

gr_online_count() {
  $MROOT -N -e "SELECT COUNT(*) FROM performance_schema.replication_group_members WHERE MEMBER_STATE='ONLINE';" 2>/dev/null | tail -1
}

# 1) 等待本机 mysqld 就绪
echo "[mgr] waiting for local mysqld ..."
for _ in $(seq 1 120); do
  $MROOT -e "SELECT 1;" >/dev/null 2>&1 && break
  sleep 2
done

# 2) 错峰: 按 NODE_INDEX 依次延迟, 降低同时抢跑概率
sleep $(( NODE_INDEX * 4 ))

# 3) 确保 Group Replication 运行(幂等): 已有 ONLINE 成员则跳过;
#    否则尝试 START; 仅当 node1 且全组无人在线时执行一次性 bootstrap
echo "[mgr] ensuring group replication is running"
for _ in $(seq 1 60); do
  online="$(gr_online_count || true)"
  [ "${online:-0}" -ge 1 ] && { echo "[mgr] group already has ${online} online member(s)"; break; }
  if $MROOT -e "START GROUP_REPLICATION;" >/dev/null 2>&1; then
    echo "[mgr] START GROUP_REPLICATION issued"
    break
  fi
  if [ "$NODE_INDEX" = "1" ]; then
    echo "[mgr] trying bootstrap on node1"
    $MROOT -e "SET GLOBAL group_replication_bootstrap_group=ON; START GROUP_REPLICATION; SET GLOBAL group_replication_bootstrap_group=OFF;" >/dev/null 2>&1 && break
  fi
  sleep 5
done

wait "$CHILD"
