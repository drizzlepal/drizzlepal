#!/bin/bash
set -e

DATADIR=/var/lib/postgresql/18/docker

# 本脚本以 root 运行: 预建目录并放开权限, 避免镜像 entrypoint 在已有数据时
# 跳过初始化阶段导致 postgres 用户无权创建目录
mkdir -p /var/lib/postgresql/18/docker
chmod 777 /var/lib/postgresql /var/lib/postgresql/18 /var/lib/postgresql/18/docker

REPL_PASSWORD=DevPgRepl@123456
PRIMARY_HOST="$DEV_HOST_IP"
PRIMARY_PORT="$POSTGRES18_HA_NODE1_PORT"
PGUSER="${POSTGRES18_HA_USER:-postgres}"

if [ ! -f "$DATADIR/PG_VERSION" ]; then
  echo "[standby] waiting for primary ${PRIMARY_HOST}:${PRIMARY_PORT} ..."
  until PGPASSWORD="$POSTGRES18_HA_PASSWORD" pg_isready -h "$PRIMARY_HOST" -p "$PRIMARY_PORT" -U "$PGUSER"; do
    sleep 3
  done
  echo "[standby] cloning primary ..."
  rm -rf "$DATADIR"/*
  PGPASSWORD="$REPL_PASSWORD" pg_basebackup -h "$PRIMARY_HOST" -p "$PRIMARY_PORT" \
    -U replicator -D "$DATADIR" -Fp -Xs -P -R
  # ensure the replication password is present in primary_conninfo
  sed -i "s/'$/ password=$REPL_PASSWORD'/" "$DATADIR/postgresql.auto.conf"
fi

exec docker-entrypoint.sh postgres \
  -c wal_level=replica \
  -c max_wal_senders=10 \
  -c max_replication_slots=10 \
  -c hot_standby=on \
  -c listen_addresses=0.0.0.0 \
  -p "${POSTGRES18_HA_NODE2_PORT}"
