#!/bin/bash
# =============================================================
# node1 初始化脚本（仅在 node01 首次启动时执行）
# 负责：创建复制账号、应用账号、监控账号
# 在 docker-entrypoint-initdb.d 阶段执行（仅 socket）
# =============================================================

set -e

# 仅 node01 执行
if [ "${HOST_NO}" != "1" ]; then
	echo "[node1-init] 当前节点非 node01 (HOST_NO=${HOST_NO})，跳过"
	exit 0
fi

SOCKET="/var/run/mysqld/mysqld.sock"
ROOT_PASS="${MYSQL_ROOT_PASSWORD}"
DB="${MYSQL_DATABASE:-drizzlepal}"

echo "[node1-init] 等待 MySQL socket 就绪..."
for i in $(seq 1 40); do
	if mysqladmin -S${SOCKET} -uroot -p"${ROOT_PASS}" ping --silent 2>/dev/null; then
		echo "[node1-init] socket 就绪"
		break
	fi
	echo "[node1-init] 第 $i 次重试..."
	sleep 3
done

echo "[node1-init] 创建账号并初始化..."
mysql -S${SOCKET} -uroot -p${ROOT_PASS} <<-EOSQL
	SET SQL_LOG_BIN = 0;

	CREATE USER IF NOT EXISTS '${MYSQL_MGR_USER}'@'%'
	  IDENTIFIED WITH mysql_native_password BY '${MYSQL_MGR_PASSWORD}';
	GRANT REPLICATION SLAVE ON *.* TO '${MYSQL_MGR_USER}'@'%';

	CREATE USER IF NOT EXISTS '${MYSQL_MGR_APP_USER}'@'%'
	  IDENTIFIED BY '${MYSQL_MGR_APP_PASSWORD}';
	GRANT ALL PRIVILEGES ON \`${DB}\`.* TO '${MYSQL_MGR_APP_USER}'@'%';

	CREATE USER IF NOT EXISTS '${MYSQL_MGR_MONITOR_USER}'@'%'
	  IDENTIFIED BY '${MYSQL_MGR_MONITOR_PASSWORD}';
	GRANT REPLICATION CLIENT, PROCESS ON *.* TO '${MYSQL_MGR_MONITOR_USER}'@'%';

	SET SQL_LOG_BIN = 1;

	CHANGE REPLICATION SOURCE TO
	  SOURCE_USER     = '${MYSQL_MGR_USER}',
	  SOURCE_PASSWORD = '${MYSQL_MGR_PASSWORD}'
	  FOR CHANNEL 'group_replication_recovery';

	FLUSH PRIVILEGES;
EOSQL

echo "[node1-init] 节点初始化完成"
