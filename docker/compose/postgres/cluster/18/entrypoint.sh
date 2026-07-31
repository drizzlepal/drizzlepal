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

        # 等待本地 PostgreSQL 实例就绪。
        # fresh replica 可能需要更久时间从 leader bootstrap/clone，60s 不够。
        echo "等待本地 PostgreSQL 实例就绪..."
        for i in $(seq 1 300); do
            if pg_isready -h 127.0.0.1 -p "${POSTGRES_PORT}" >/dev/null 2>&1; then
                echo "本地 PostgreSQL 实例就绪 (${i}s)"
                break
            fi
            if [ "$i" -eq 300 ]; then
                echo "错误: 等待超时"
                exit 1
            fi
            sleep 1
        done

        INIT_TABLE_SQL="CREATE TABLE IF NOT EXISTS public.drizzlepal_cluster_init (marker text PRIMARY KEY, created_at timestamptz DEFAULT now() NOT NULL);"

        echo "等待 leader 就绪并确认初始化状态..."
        for i in $(seq 1 120); do
            IN_RECOVERY=$(PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -tAc "SELECT pg_is_in_recovery();" 2>/dev/null || echo "t")

            if [ "$IN_RECOVERY" = "f" ]; then
                echo "当前节点已成为 leader (${i}s)"

                PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -c "$INIT_TABLE_SQL"

                INIT_DONE=$(PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -tAc "SELECT 1 FROM public.drizzlepal_cluster_init WHERE marker = \$\$bootstrap_done\$\$;" 2>/dev/null || true)

                if [ "$INIT_DONE" != "1" ] && [ -d /docker-entrypoint-initdb.d ]; then
                    echo "当前 leader 执行集群初始化脚本..."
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
                    PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -c "INSERT INTO public.drizzlepal_cluster_init(marker) VALUES (\$\$bootstrap_done\$\$) ON CONFLICT (marker) DO NOTHING;"
                    echo "集群初始化脚本执行完成"
                else
                    echo "集群初始化已完成，leader 无需重复执行"
                fi

                break
            fi

            INIT_VISIBLE=$(PGPASSWORD="${PATRONI_POSTGRES_SUPERUSER_PASSWORD}" psql -h 127.0.0.1 -p "${POSTGRES_PORT}" -U "${PATRONI_POSTGRES_SUPERUSER}" -d postgres -tAc "SELECT 1 FROM public.drizzlepal_cluster_init WHERE marker = \$\$bootstrap_done\$\$;" 2>/dev/null || true)
            if [ "$INIT_VISIBLE" = "1" ]; then
                echo "检测到 leader 已完成初始化，当前节点继续作为 secondary 运行 (${i}s)"
                break
            fi

            if [ "$i" -eq 120 ]; then
                echo "错误: 等待 leader/初始化完成超时"
                exit 1
            fi
            sleep 1
        done

        wait $PATRONI_PID
    '
fi

exec patroni /etc/patroni/patroni.yml
