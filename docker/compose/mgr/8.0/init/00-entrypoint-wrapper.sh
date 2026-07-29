#!/bin/bash
set -e

# 只有 root 时才渲染（防止 gosu 重入）
if [ "$(id -u)" = "0" ]; then
	echo "[init] 渲染配置模板 -> /etc/mysql/conf.d/my.cnf (HOST_NO=${HOST_NO})"

	TEMPLATE="/etc/mysql/conf.d/my.cnf.tpl"

	# 根据 HOST_NO 动态计算端口变量
	MYSQL_PORT_VAR="NODE${HOST_NO}_MYSQL_PORT"
	MGR_PORT_VAR="NODE${HOST_NO}_MGR_PORT"
	MYSQL_PORT="${!MYSQL_PORT_VAR}"
	MGR_PORT="${!MGR_PORT_VAR}"
	SERVER_ID="${HOST_NO}"

	# node01 启用 X Plugin，node02~node05 禁用
	if [ "${HOST_NO}" = "1" ]; then
		MYSQLX_LINE=""
	else
		MYSQLX_LINE="mysqlx                             = 0"
	fi

	echo "[init] SERVER_ID=${SERVER_ID} MYSQL_PORT=${MYSQL_PORT} MGR_PORT=${MGR_PORT} LOCAL_IP=${LOCAL_IP}"

	cat "$TEMPLATE" |
		sed "s/\${SERVER_ID}/${SERVER_ID}/g" |
		sed "s/\${MYSQL_PORT}/${MYSQL_PORT}/g" |
		sed "s/\${MGR_PORT}/${MGR_PORT}/g" |
		sed "s/\${LOCAL_IP}/${LOCAL_IP}/g" |
		sed "s/\${MGR_GROUP_NAME}/${MGR_GROUP_NAME}/g" |
		sed "s/\${MGR_GROUP_SEEDS}/${MGR_GROUP_SEEDS}/g" |
		sed "s|\${MYSQLX_LINE}|${MYSQLX_LINE}|g" \
			>/etc/mysql/conf.d/my.cnf

	echo "[init] 渲染完成: $(grep '^server-id\|^port\|local_address' /etc/mysql/conf.d/my.cnf)"

	# 如果存在 after-enterpoint 脚本，在后台等待正式服务器就绪后执行
	for script in /init/*-after-enterpoint.sh; do
		[ -f "$script" ] && "$script" &
	done
fi

exec /usr/local/bin/docker-entrypoint.sh "$@"
