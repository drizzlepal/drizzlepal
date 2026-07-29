#!/bin/bash
set -e

SRC="/etc/proxysql.cnf"
TMP="/tmp/proxysql-rendered.cnf"

echo "[proxysql-wrapper] 渲染配置文件..."
cat "$SRC" |
	sed "s/\${NODE1_MYSQL_PORT}/${NODE1_MYSQL_PORT}/g" |
	sed "s/\${NODE1_HOST_IP}/${NODE1_HOST_IP}/g" |
	sed "s/\${NODE2_MYSQL_PORT}/${NODE2_MYSQL_PORT}/g" |
	sed "s/\${NODE2_HOST_IP}/${NODE2_HOST_IP}/g" |
	sed "s/\${NODE3_MYSQL_PORT}/${NODE3_MYSQL_PORT}/g" |
	sed "s/\${NODE3_HOST_IP}/${NODE3_HOST_IP}/g" |
	sed "s/\${NODE4_MYSQL_PORT}/${NODE4_MYSQL_PORT}/g" |
	sed "s/\${NODE4_HOST_IP}/${NODE4_HOST_IP}/g" |
	sed "s/\${NODE5_MYSQL_PORT}/${NODE5_MYSQL_PORT}/g" |
	sed "s/\${NODE5_HOST_IP}/${NODE5_HOST_IP}/g" |
	sed "s/\${PROXYSQL_PORT}/${PROXYSQL_PORT}/g" |
	sed "s/\${PROXYSQL_ADMIN_PORT}/${PROXYSQL_ADMIN_PORT}/g" |
	sed "s/\${MYSQL_DATABASE}/${MYSQL_DATABASE}/g" |
	sed "s/\${MYSQL_MGR_APP_USER}/${MYSQL_MGR_APP_USER}/g" |
	sed "s/\${MYSQL_MGR_APP_PASSWORD}/${MYSQL_MGR_APP_PASSWORD}/g" |
	sed "s/\${PROXYSQL_MGR_ADMIN_USER}/${PROXYSQL_MGR_ADMIN_USER}/g" |
	sed "s/\${PROXYSQL_MGR_ADMIN_PASSWORD}/${PROXYSQL_MGR_ADMIN_PASSWORD}/g" |
	sed "s/\${PROXYSQL_MONITOR_USER}/${PROXYSQL_MONITOR_USER}/g" |
	sed "s/\${MYSQL_MGR_MONITOR_PASSWORD}/${MYSQL_MGR_MONITOR_PASSWORD}/g" \
		>"$TMP"

echo "[proxysql-wrapper] 端口配置："
grep -E 'mysql_ifaces|interfaces|port=' "$TMP" | head -10

exec proxysql --config "$TMP" --foreground "$@"
