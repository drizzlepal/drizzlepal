[mysqld]
server-id=__SERVER_ID__
port=__PORT__
mysqlx_port=__XPORT__
report_host=__HOST__
bind-address=0.0.0.0
skip-name-resolve

gtid_mode=ON
enforce_gtid_consistency=ON
master_info_repository=TABLE
relay_log_info_repository=TABLE
binlog_checksum=NONE
log_bin=binlog
relay_log=relay-bin
transaction_write_set_extraction=XXHASH64

plugin_load_add=group_replication.so
loose-group_replication_group_name="aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
loose-group_replication_start_on_boot=OFF
loose-group_replication_local_address="__HOST__:__COMM_PORT__"
loose-group_replication_group_seeds="__SEEDS__"
loose-group_replication_bootstrap_group=OFF
loose-group_replication_single_primary_mode=ON
loose-group_replication_enforce_update_everywhere_checks=OFF
