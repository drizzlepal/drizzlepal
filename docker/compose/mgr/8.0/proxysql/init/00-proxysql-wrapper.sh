#!/bin/bash
set -e

SRC="/etc/proxysql.cnf"
TMP="/tmp/proxysql-rendered.cnf"

MYSQL_SERVERS_BLOCK=""
OLD_IFS="$IFS"
IFS=','
for backend_spec in ${PROXYSQL_BACKEND_SERVERS}; do
	IFS=':' read -r backend_no backend_host backend_port <<-EOF
${backend_spec}
EOF
	IFS=','

	if [ -z "${backend_no}" ] || [ -z "${backend_host}" ] || [ -z "${backend_port}" ]; then
		continue
	fi

	if [ "${backend_no}" = "1" ]; then
		MYSQL_SERVERS_BLOCK="${MYSQL_SERVERS_BLOCK}    { hostname=\"${backend_host}\", port=${backend_port}, hostgroup=10, max_connections=200, weight=1 },\n"
	fi
	MYSQL_SERVERS_BLOCK="${MYSQL_SERVERS_BLOCK}    { hostname=\"${backend_host}\", port=${backend_port}, hostgroup=20, max_connections=200, weight=1 },\n"
done
IFS="$OLD_IFS"
MYSQL_SERVERS_BLOCK=${MYSQL_SERVERS_BLOCK%\\n}

echo "[proxysql-wrapper] 渲染配置文件..."
cat "$SRC" |
	sed "s/\${PROXYSQL_PORT}/${PROXYSQL_PORT}/g" |
	sed "s/\${PROXYSQL_ADMIN_PORT}/${PROXYSQL_ADMIN_PORT}/g" |
	sed "s/\${MYSQL_DATABASE}/${MYSQL_DATABASE}/g" |
	sed "s/\${MYSQL_MGR_APP_USER}/${MYSQL_MGR_APP_USER}/g" |
	sed "s/\${MYSQL_MGR_APP_PASSWORD}/${MYSQL_MGR_APP_PASSWORD}/g" |
	sed "s/\${PROXYSQL_MGR_ADMIN_USER}/${PROXYSQL_MGR_ADMIN_USER}/g" |
	sed "s/\${PROXYSQL_MGR_ADMIN_PASSWORD}/${PROXYSQL_MGR_ADMIN_PASSWORD}/g" |
	sed "s/\${PROXYSQL_MONITOR_USER}/${PROXYSQL_MONITOR_USER}/g" |
	sed "s/\${MYSQL_MGR_MONITOR_PASSWORD}/${MYSQL_MGR_MONITOR_PASSWORD}/g" |
	sed "s|\${MYSQL_SERVERS_BLOCK}|${MYSQL_SERVERS_BLOCK}|g" \
		>"$TMP"

echo "[proxysql-wrapper] 端口配置："
grep -E 'mysql_ifaces|interfaces|port=' "$TMP" | head -10

exec proxysql --config "$TMP" --foreground "$@"
