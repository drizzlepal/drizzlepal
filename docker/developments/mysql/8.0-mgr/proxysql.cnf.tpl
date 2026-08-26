datadir="/var/lib/proxysql"

admin_variables=
{
    admin_credentials="admin:admin"
    mysql_ifaces="0.0.0.0:${PROXYSQL_ADMIN_PORT}"
}

mysql_variables=
{
    threads=4
    max_connections=2048
    default_query_delay=0
    default_query_timeout=36000000
    have_compress=true
    poll_timeout=2000
    interfaces="0.0.0.0:${PROXYSQL_MYSQL_PORT}"
    default_schema="information_schema"
    stacksize=1048576
    server_version="8.0.0"
    connect_timeout_server=3000
}

mysql_servers =
(
    { address="${DEV_HOST_IP}:${MYSQL_MGR_NODE1_PORT}" , port=${MYSQL_MGR_NODE1_PORT} , hostgroup=0 , weight=100 },
    { address="${DEV_HOST_IP}:${MYSQL_MGR_NODE2_PORT}" , port=${MYSQL_MGR_NODE2_PORT} , hostgroup=0 , weight=100 },
    { address="${DEV_HOST_IP}:${MYSQL_MGR_NODE3_PORT}" , port=${MYSQL_MGR_NODE3_PORT} , hostgroup=0 , weight=100 }
)

mysql_users =
(
    { username="${MYSQL_ROOT_USER}" , password="${MYSQL_ROOT_PASSWORD}" , default_hostgroup=0 , active=1 }
)

mysql_replication_hostgroups =
(
    { writer_hostgroup=0 , reader_hostgroup=1 , comment="mgr" }
)
