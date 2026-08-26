global
    log stdout format raw local0
    maxconn 2048

defaults
    log global
    mode tcp
    option tcplog
    timeout client 30m
    timeout connect 5s
    timeout server 30m
    timeout check 5s

frontend pg_rw
    bind 0.0.0.0:${POSTGRES18_HA_HAPROXY_RW_PORT}
    default_backend pg_rw_backend

frontend pg_ro
    bind 0.0.0.0:${POSTGRES18_HA_HAPROXY_RO_PORT}
    default_backend pg_ro_backend

# 写流量只路由到主库
backend pg_rw_backend
    option pgsql-check user ${POSTGRES18_HA_USER}
    server pg1 ${DEV_HOST_IP}:${POSTGRES18_HA_NODE1_PORT} check

# 读流量只路由到备库(流复制)
backend pg_ro_backend
    option pgsql-check user ${POSTGRES18_HA_USER}
    server pg2 ${DEV_HOST_IP}:${POSTGRES18_HA_NODE2_PORT} check
