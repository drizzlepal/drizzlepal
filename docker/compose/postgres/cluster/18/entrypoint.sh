#!/bin/bash
set -eu

envsubst </etc/patroni/patroni.yml.template >/etc/patroni/patroni.yml

if [ "$(id -u)" = '0' ]; then
    mkdir -p /var/lib/postgresql/data /var/run/postgresql
    chown -R postgres:postgres /var/lib/postgresql /var/run/postgresql
    chmod 2775 /var/run/postgresql

    # 后台启动 Patroni
    exec gosu postgres bash -c '
        patroni /etc/patroni/patroni.yml &
        PATRONI_PID=$!

        # 等待 primary 就绪
        echo "等待 primary 就绪..."
        for i in $(seq 1 60); do
            if pg_isready -h 127.0.0.1 -p "${POSTGRES_PORT}" >/dev/null 2>&1; then
                echo "primary 就绪 (${i}s)"
                break
            fi
            if [ "$i" -eq 60 ]; then
                echo "错误: 等待超时"
                exit 1
            fi
            sleep 1
        done

        # 等待 Patroni 提升为 leader（可写模式）
        echo "等待 leader 可写..."
        for i in $(seq 1 60); do
            IN_RECOVERY=$(PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -tAc "SELECT pg_is_in_recovery();" 2>/dev/null || echo "t")
            if [ "$IN_RECOVERY" = "f" ]; then
                echo "leader 可写 (${i}s)"
                break
            fi
            if [ "$i" -eq 60 ]; then
                echo "错误: 等待 leader 超时"
                exit 1
            fi
            sleep 1
        done

        # 执行 docker-entrypoint-initdb.d/ 中的初始化脚本（仅首次）
        INIT_FLAG="/var/lib/postgresql/data/.init_done"
        if [ ! -f "$INIT_FLAG" ] && [ -d /docker-entrypoint-initdb.d ]; then
            for f in /docker-entrypoint-initdb.d/*; do
                [ -f "$f" ] || continue
                case "$f" in
                    *.sql)
                        echo "执行 $f ..."
                        PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -f "$f"
                        ;;
                    *.sh)
                        echo "执行 $f ..."
                        bash "$f"
                        ;;
                    *.sql.gz)
                        echo "执行 $f ..."
                        gunzip -c "$f" | PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres
                        ;;
                esac
            done
            touch "$INIT_FLAG"
            echo "初始化脚本执行完成"
        fi

        wait $PATRONI_PID
    '
fi

exec patroni /etc/patroni/patroni.yml
