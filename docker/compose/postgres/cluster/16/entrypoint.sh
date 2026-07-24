#!/bin/sh
set -eu

envsubst </etc/patroni/patroni.yml.template >/etc/patroni/patroni.yml

if [ "$(id -u)" = '0' ]; then
    mkdir -p /var/lib/postgresql/data /var/run/postgresql
    chown -R postgres:postgres /var/lib/postgresql /var/run/postgresql
    chmod 2775 /var/run/postgresql
    exec gosu postgres patroni /etc/patroni/patroni.yml
fi

exec patroni /etc/patroni/patroni.yml
