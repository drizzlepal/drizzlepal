[mysqld]

# ── 基础 ──────────────────────────────────────────────────────
server-id                          = ${SERVER_ID}
port                               = ${MYSQL_PORT}
bind-address                       = 0.0.0.0
character-set-server               = utf8mb4
collation-server                   = utf8mb4_unicode_ci
default-time-zone                  = +08:00

# ── GTID（MGR 强制要求）─────────────────────────────────────────
gtid-mode                          = ON
enforce-gtid-consistency           = ON

# ── Binlog（MGR 强制要求）──────────────────────────────────────
log-bin                            = mysql-bin
binlog-checksum                    = NONE
log_replica_updates                = ON
binlog_format                      = ROW

# ── MGR 插件核心配置 ────────────────────────────────────────────
plugin-load-add                    = group_replication.so
plugin-load-add                    = mysql_clone.so

loose_group_replication_group_name       = ${MGR_GROUP_NAME}
loose_group_replication_start_on_boot    = OFF

loose_group_replication_local_address    = "${LOCAL_IP}:${MGR_PORT}"

loose_group_replication_group_seeds      = ${MGR_GROUP_SEEDS}

loose_group_replication_ip_allowlist           = "133.194.12.0/24,127.0.0.1,localhost"

loose_group_replication_single_primary_mode = ON
loose_group_replication_enforce_update_everywhere_checks = OFF

# ── InnoDB ────────────────────────────────────────────────────
innodb-buffer-pool-size            = 512M
innodb-flush-log-at-trx-commit     = 1
innodb-file-per-table              = 1

# ── X Plugin ──────────────────────────────────────────────────
${MYSQLX_LINE}

# ── 连接 ─────────────────────────────────────────────────────
max-connections                    = 500
wait-timeout                       = 600
