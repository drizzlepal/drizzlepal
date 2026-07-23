#!/bin/sh
set -eu

envsubst </etc/patroni/patroni.yml.template >/etc/patroni/patroni.yml

exec patroni /etc/patroni/patroni.yml
