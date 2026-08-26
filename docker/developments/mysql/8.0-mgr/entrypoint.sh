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

exec docker-entrypoint.sh mysqld
