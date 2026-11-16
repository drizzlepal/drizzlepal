#!/bin/bash
# 后端构建脚本：清理、编译、打包并安装后端所有模块到本地 Maven 仓库。
# 用法:
#   bash scripts/rebuild-backend.sh              # 使用默认 JAVA_HOME（mavne 17）
#   JAVA_HOME=/path/to/java17 bash scripts/rebuild-backend.sh  # 指定 Java 17
# 说明：后端构建必须使用 mvnd（不是 mvn），JAVA_HOME 必须是 Java 17。
set -euo pipefail

REPO_ROOT="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)"
cd "$REPO_ROOT"

# MVND 路径：优先使用 VS Code tasks.json 中配置的 mvnd 路径，退回到 PATH 中的 mvnd
if [ -x "/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd" ]; then
    MVND="/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd"
else
    MVND="$(command -v mvnd || true)"
fi
if [ -z "${MVND}" ]; then
    echo "✗ 找不到 mvnd，请先安装 mvnd 或确保已通过 mise 安装" >&2
    exit 1
fi

# JAVA_HOME：必须是 Java 17
detect_java17() {
    if [ -x "/home/songyu/data/mise/installs/java/liberica-17.0.16+12/bin/java" ]; then
        echo "/home/songyu/data/mise/installs/java/liberica-17.0.16+12"
    elif [ -x "/home/songyu/data/mise/installs/java/17.0.2/bin/java" ]; then
        echo "/home/songyu/data/mise/installs/java/17.0.2"
    else
        echo ""
    fi
}

validate_java17() {
    local java_home="$1"
    if [ -z "$java_home" ] || [ ! -x "${java_home}/bin/java" ]; then
        return 1
    fi
    local ver
    ver="$("${java_home}/bin/java" -version 2>&1 | head -1 | sed -E 's/.*version "([0-9]+).*/\1/')"
    [ "${ver}" = "17" ]
}

if [ -n "${JAVA_HOME:-}" ] && validate_java17 "${JAVA_HOME}"; then
    # 环境变量 JAVA_HOME 已设置且为 Java 17，直接使用
    :
else
    # JAVA_HOME 未设置，或设置但不是 Java 17/路径不存在，尝试自动检测
    auto_java="$(detect_java17)"
    if [ -z "${auto_java}" ]; then
        if [ -n "${JAVA_HOME:-}" ]; then
            echo "✗ JAVA_HOME 指向的不是 Java 17 或路径不存在 (当前: ${JAVA_HOME})" >&2
        else
            echo "✗ JAVA_HOME 未设置，且未找到 Java 17" >&2
        fi
        echo "  请执行: export JAVA_HOME=/path/to/java17 后重试" >&2
        exit 1
    fi
    export JAVA_HOME="${auto_java}"
fi

SETTINGS="${REPO_ROOT}/backend/settings/settings.xml"
POM="${REPO_ROOT}/backend/pom.xml"

if [ ! -f "${SETTINGS}" ]; then
    echo "✗ settings.xml 不存在: ${SETTINGS}" >&2
    exit 1
fi
if [ ! -f "${POM}" ]; then
    echo "✗ pom.xml 不存在: ${POM}" >&2
    exit 1
fi

echo "[rebuild-backend] 使用 JAVA_HOME=${JAVA_HOME}"
echo "[rebuild-backend] 使用 MVND=${MVND}"
echo "[rebuild-backend] 开始 clean compile package install ..."

# -T 1：串行构建模块。
# 各 domain 的 *IntegrationTest 均使用 Testcontainers 启动独立 PG/Redis 容器，
# mvnd 默认按 CPU 核数并行构建模块，会同时拉起十几个 Postgres 容器，
# 导致 "Timed out waiting for database system is ready to accept connections" 类
# 误报失败（单模块串行执行则全部通过）。
"${MVND}" -e -s "${SETTINGS}" -f "${POM}" -T 1 clean compile package install

echo "[rebuild-backend] 构建完成 ✓"
