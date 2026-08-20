#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
HOST_DIR="$(dirname "$(dirname "$SCRIPT_DIR")")"
source "$HOST_DIR/../../../scripts/docker-common.sh"

ENV_DIR="$(dirname "$HOST_DIR")"
COMMON_DIR="$(dirname "$ENV_DIR")"
HOSTS_FILE="$HOST_DIR/../hosts"

load_path_env_file "$ENV_DIR"
load_path_env_file "$COMMON_DIR"

MINIO_API_ADDR="http://$(get_ip_by_hostname "$HOSTS_FILE" node01):28001"
MINIO_ROOT_USER="${MINIO_ROOT_USER}"
MINIO_ROOT_PASSWORD="${MINIO_ROOT_PASSWORD}"
MINIO_DEFAULT_BUCKETS="${MINIO_DEFAULT_BUCKETS:-drizzlepal}"

for bucket in $(printf '%s\n' "$MINIO_DEFAULT_BUCKETS" | tr ',[:space:]' '\n' | awk 'NF && !seen[$0]++'); do
	docker run --rm --network host --entrypoint /bin/sh quay.io/minio/mc:latest -lc \
		"mc alias set local '$MINIO_API_ADDR' '$MINIO_ROOT_USER' '$MINIO_ROOT_PASSWORD' >/dev/null && mc mb --ignore-existing 'local/${bucket}' >/dev/null"
	echo "MinIO bucket 已确保存在: ${bucket}"
done
