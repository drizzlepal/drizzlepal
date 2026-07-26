#!/bin/bash
# post_init.sh - 在 init.sql 之后执行
# 设置 gitea 数据库的 schema 权限

set -e

GITEA_DB="${GITEA_DB_NAME:-gitea}"
GITEA_USER="${GITEA_DB_USER:-gitea}"

echo "设置 gitea 数据库 schema 权限..."

# 连接到 gitea 数据库创建 schema 并授权
PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d "${GITEA_DB}" -c "
CREATE SCHEMA IF NOT EXISTS ${GITEA_USER};
GRANT ALL ON SCHEMA ${GITEA_USER} TO ${GITEA_USER};
ALTER DATABASE ${GITEA_DB} SET search_path TO ${GITEA_USER}, public;
GRANT ALL PRIVILEGES ON DATABASE ${GITEA_DB} TO ${GITEA_USER};
"

echo "gitea 数据库 schema 设置完成"
