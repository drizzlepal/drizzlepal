#!/bin/sh
nc -z 127.0.0.1 "${POSTGRES_HA_PORT:-5432}"
