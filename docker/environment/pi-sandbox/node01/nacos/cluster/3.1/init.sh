#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "========== Nacos 数据库初始化 =========="
bash "$SCRIPT_DIR/db-init.sh"

echo "========== Nacos 用户初始化 =========="
bash "$SCRIPT_DIR/user-init.sh"

echo "========== Nacos 初始化完成 =========="
