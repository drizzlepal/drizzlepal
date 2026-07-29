#!/bin/bash
# =============================================================
# node2~node5 初始化脚本
# 在 docker-entrypoint-initdb.d 阶段执行（仅 socket）
# =============================================================

set -e

# 仅 node2~node5 执行
if [ "${HOST_NO}" = "1" ]; then
	echo "[node-join] 当前节点为 node01 (HOST_NO=${HOST_NO})，跳过"
	exit 0
fi

SOCKET="/var/run/mysqld/mysqld.sock"
ROOT_PASS="${MYSQL_ROOT_PASSWORD}"
DB="${MYSQL_DATABASE:-drizzlepal}"
MYSQL="mysql -S${SOCKET} -uroot -p${ROOT_PASS}"

echo "[node-join] 等待 MySQL socket 就绪 (HOST_NO=${HOST_NO})..."
for i in $(seq 1 40); do
	if mysqladmin -S${SOCKET} -uroot -p"${ROOT_PASS}" ping --silent 2>/dev/null; then
		echo "[node-join] socket 就绪"
		break
	fi
	echo "[node-join] 第 $i 次重试..."
	sleep 3
done

echo "[node-join] 创建复制账号、应用账号和监控账号..."
${MYSQL} <<-EOSQL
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

	  FLUSH PRIVILEGES;

	  SET SQL_LOG_BIN = 1;

	  CHANGE REPLICATION SOURCE TO
	    SOURCE_USER     = '${MYSQL_MGR_USER}',
	    SOURCE_PASSWORD = '${MYSQL_MGR_PASSWORD}'
	    FOR CHANNEL 'group_replication_recovery';
EOSQL

echo "[node-join] 节点 (HOST_NO=${HOST_NO}) 初始化完成"
echo "[node-join] 注意：MGR 加入将在主服务器启动后由 join-after-enterpoint.sh 完成"
