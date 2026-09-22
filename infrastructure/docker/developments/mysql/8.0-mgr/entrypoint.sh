#!/usr/bin/env bash
set -euo pipefail

: "${NODE_INDEX:?NODE_INDEX required}"
: "${MYSQL_PORT:?MYSQL_PORT required}"
: "${MYSQL_XPORT:?MYSQL_XPORT required}"
: "${MYSQL_COMM_PORT:?MYSQL_COMM_PORT required}"
: "${DEV_HOST_IP:?DEV_HOST_IP required}"
: "${MYSQL_ROOT_PASSWORD:?MYSQL_ROOT_PASSWORD required}"
: "${MYSQL_REPL_PASSWORD:?MYSQL_REPL_PASSWORD required}"
: "${MYSQL_DEFAULT_DATABASE:?MYSQL_DEFAULT_DATABASE required}"
: "${MYSQL_MGR_NODE1_PORT:?MYSQL_MGR_NODE1_PORT required}"
: "${MYSQL_MGR_NODE2_PORT:?MYSQL_MGR_NODE2_PORT required}"
: "${MYSQL_MGR_NODE3_PORT:?MYSQL_MGR_NODE3_PORT required}"

SEEDS="${DEV_HOST_IP}:${MYSQL_MGR_NODE1_COMM_PORT},${DEV_HOST_IP}:${MYSQL_MGR_NODE2_COMM_PORT},${DEV_HOST_IP}:${MYSQL_MGR_NODE3_COMM_PORT}"

sed -e "s/__SERVER_ID__/${NODE_INDEX}/g" \
    -e "s/__PORT__/${MYSQL_PORT}/g" \
    -e "s/__XPORT__/${MYSQL_XPORT}/g" \
    -e "s/__HOST__/${DEV_HOST_IP}/g" \
    -e "s/__COMM_PORT__/${MYSQL_COMM_PORT}/g" \
    -e "s/__SEEDS__/${SEEDS}/g" \
    -e "s/__REPL_PASSWORD__/${MYSQL_REPL_PASSWORD}/g" \
    /etc/mysql/my.cnf.tpl > /etc/mysql/my.cnf

# 后台启动官方 entrypoint(mysqld 前台运行于子进程中)
/usr/local/bin/docker-entrypoint.sh mysqld &
CHILD=$!

term() { kill -TERM "$CHILD" 2>/dev/null || true; wait "$CHILD" 2>/dev/null || true; exit 0; }
trap term TERM INT

MLOCAL="mysql -uroot -p${MYSQL_ROOT_PASSWORD} --connect-timeout=3"
MNODE1="mysql -h127.0.0.1 -P${MYSQL_MGR_NODE1_PORT} -uroot -p${MYSQL_ROOT_PASSWORD} --connect-timeout=3"

# 查询指定节点组内 ONLINE 成员数(host 网络, 失败返回 0)
online_count_on() {
  local port="$1" out=""
  out=$(mysql -h127.0.0.1 -P"${port}" -uroot -p"${MYSQL_ROOT_PASSWORD}" --connect-timeout=3 \
    -N -e "SELECT COUNT(*) FROM performance_schema.replication_group_members WHERE MEMBER_STATE='ONLINE';" 2>/dev/null | tail -1) || out=""
  echo "${out:-0}"
}

# 1) 等待本机 mysqld 就绪
echo "[mgr] waiting for local mysqld ..."
for _ in $(seq 1 120); do
  $MLOCAL -e "SELECT 1;" >/dev/null 2>&1 && break
  sleep 2
done

# 2) 错峰启动, node1 优先引导
sleep $(( NODE_INDEX * 4 ))

# 3) 确保 recovery/monitor 用户存在(仅缺失时创建, 避免重启时产生多余本地事务导致 GTID 分歧)
echo "[mgr] ensuring service users exist"
repl_exists=$($MLOCAL -N -e "SELECT 1 FROM mysql.user WHERE user='repl' AND host='%' LIMIT 1;" 2>/dev/null | tail -1 || true)
if [ -z "${repl_exists}" ]; then
  $MLOCAL -e "CREATE USER 'repl'@'%' IDENTIFIED BY '${MYSQL_REPL_PASSWORD}'; GRANT REPLICATION SLAVE, BACKUP_ADMIN, CLONE_ADMIN, CONNECTION_ADMIN ON *.* TO 'repl'@'%';" \
    || echo "[mgr] WARN: create recovery user failed"
fi
monitor_exists=$($MLOCAL -N -e "SELECT 1 FROM mysql.user WHERE user='monitor' AND host='%' LIMIT 1;" 2>/dev/null | tail -1 || true)
if [ -z "${monitor_exists}" ]; then
  # proxysql 默认以 monitor/monitor 做后端健康检查
  $MLOCAL -e "CREATE USER 'monitor'@'%' IDENTIFIED BY 'monitor'; GRANT USAGE ON *.* TO 'monitor'@'%';" \
    || echo "[mgr] WARN: create monitor user failed"
fi
# node1 默认创建业务库(引导前建库, 随组复制到其他节点; 仅缺失时创建避免产生多余事务)
if [ "$NODE_INDEX" = "1" ]; then
  default_exists=$($MLOCAL -N -e "SELECT 1 FROM information_schema.SCHEMATA WHERE SCHEMA_NAME='${MYSQL_DEFAULT_DATABASE}';" 2>/dev/null | tail -1 || true)
  if [ -z "${default_exists}" ]; then
    $MLOCAL -e "CREATE DATABASE \`${MYSQL_DEFAULT_DATABASE}\`;" || echo "[mgr] WARN: create default database failed"
  fi
fi

if [ "$NODE_INDEX" = "1" ]; then
  # 4) node1: 优先加入已有组, 组不存在且其他节点均无组时才 bootstrap
  # recovery 凭据必须通过 CHANGE REPLICATION SOURCE TO FOR CHANNEL group_replication_recovery 持久化
  echo "[mgr] node1: START GROUP_REPLICATION"
  $MLOCAL -e "CHANGE REPLICATION SOURCE TO SOURCE_USER='repl', SOURCE_PASSWORD='${MYSQL_REPL_PASSWORD}' FOR CHANNEL 'group_replication_recovery';" >/dev/null 2>&1
  if $MLOCAL -e "START GROUP_REPLICATION;" >/dev/null 2>&1; then
    echo "[mgr] node1 joined existing group"
  elif [ "$(online_count_on "${MYSQL_MGR_NODE2_PORT}")$(online_count_on "${MYSQL_MGR_NODE3_PORT}")" = "00" ]; then
    echo "[mgr] no group anywhere, bootstrapping on node1"
    $MLOCAL -e "SET GLOBAL group_replication_bootstrap_group=ON; START GROUP_REPLICATION; SET GLOBAL group_replication_bootstrap_group=OFF;" \
      || echo "[mgr] WARN: bootstrap failed"
  else
    echo "[mgr] group exists on other members, retrying join"
    for _ in $(seq 1 30); do
      sleep 10
      $MLOCAL -e "START GROUP_REPLICATION;" >/dev/null 2>&1 && { echo "[mgr] node1 joined"; break; }
    done
  fi
else
  # 4) node2/3: 以 node1 为探针等待组出现
  echo "[mgr] node${NODE_INDEX}: waiting for group to come online"
  online=""
  for _ in $(seq 1 150); do
    online=$(online_count_on "${MYSQL_MGR_NODE1_PORT}")
    [ "${online:-0}" -ge 1 ] && break
    sleep 4
  done
  if [ "${online:-0}" -ge 1 ]; then
    # 加入前与组对账: 本地 GTID 与组不一致即全量重建。
    # 注意顺序: 先 DROP 再 RESET MASTER, 保证清理动作自身的事务被 RESET 清掉,
    # 否则会产生组外本地事务导致加入被拒(MY-011522)。
    group_gtid=$($MNODE1 -N -e "SELECT @@GLOBAL.gtid_executed;" 2>/dev/null | tail -1 || true)
    if [ -n "${group_gtid}" ]; then
      local_gtid=$($MLOCAL -N -e "SELECT @@GLOBAL.gtid_executed;" 2>/dev/null | tail -1 || true)
      if [ "${local_gtid}" != "${group_gtid}" ]; then
        echo "[mgr] local state differs from group, re-provisioning"
        $MLOCAL -e "DROP DATABASE IF EXISTS devdb; DROP USER IF EXISTS 'devuser'@'%','repl'@'%','monitor'@'%'; RESET MASTER;" \
          || echo "[mgr] WARN: re-provision prep failed"
      fi
    fi
    echo "[mgr] node${NODE_INDEX}: joining group"
    $MLOCAL -e "CHANGE REPLICATION SOURCE TO SOURCE_USER='repl', SOURCE_PASSWORD='${MYSQL_REPL_PASSWORD}' FOR CHANNEL 'group_replication_recovery';" >/dev/null 2>&1
    for _ in $(seq 1 30); do
      if $MLOCAL -e "START GROUP_REPLICATION;" >/dev/null 2>&1; then
        echo "[mgr] START GROUP_REPLICATION issued"
        break
      fi
      sleep 10
    done
  else
    echo "[mgr] group never came online, giving up join (mysqld stays up)"
  fi
fi

wait "$CHILD"
