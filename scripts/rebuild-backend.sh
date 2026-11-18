#!/bin/bash
# 后端构建脚本：清理、编译、打包并安装后端模块到本地 Maven 仓库。
#
# 用法:
#   bash scripts/rebuild-backend.sh                       # 全量构建（默认，最慢）
#   bash scripts/rebuild-backend.sh tag                   # 只构建 tag 域（含其上游依赖，-am）
#   bash scripts/rebuild-backend.sh tag content           # 多个目标一起构建
#   bash scripts/rebuild-backend.sh domains/tag/application   # 精确到子模块路径
#   bash scripts/rebuild-backend.sh --skip-tests tag      # 跳过测试（同时关掉 JaCoCo 门禁）
#   bash scripts/rebuild-backend.sh --list                # 列出可传的目标名
#   JAVA_HOME=/path/to/java17 bash scripts/rebuild-backend.sh tag   # 指定 Java 17
#
# 目标名解析规则（按顺序尝试）：
#   1. backend/ 下的相对目录（如 domains/tag、commons/web、domains/auth/infrastructure）
#   2. 模块目录名精确匹配（如 tag → domains/tag/pom.xml）
#   3. 相对路径后缀匹配（如 auth/application → domains/auth/application）
# 命中的模块会配合 -am 一起构建其上游依赖，保证本地仓库里的依赖是最新的。
#
# 说明：后端构建必须使用 mvnd（不是 mvn），JAVA_HOME 必须是 Java 17。
set -euo pipefail

REPO_ROOT="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)"
cd "$REPO_ROOT"

# ---------- 参数解析 ----------
SKIP_TESTS=false
LIST_TARGETS=false
TARGETS=()
for arg in "$@"; do
    case "${arg}" in
        --skip-tests|-s) SKIP_TESTS=true ;;
        --list|-l) LIST_TARGETS=true ;;
        -h|--help)
            sed -n '2,20p' "$0" | sed 's/^# \{0,1\}//'
            exit 0
            ;;
        -*)
            echo "✗ 未知参数: ${arg}（可用 --skip-tests / --list / --help）" >&2
            exit 1
            ;;
        *) TARGETS+=("${arg}") ;;
    esac
done

# ---------- MVND 路径：优先使用 VS Code tasks.json 中配置的 mvnd 路径，退回到 PATH 中的 mvnd ----------
if [ -x "/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd" ]; then
    MVND="/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd"
else
    MVND="$(command -v mvnd || true)"
fi
if [ -z "${MVND}" ]; then
    echo "✗ 找不到 mvnd，请先安装 mvnd 或确保已通过 mise 安装" >&2
    exit 1
fi

# ---------- JAVA_HOME：必须是 Java 17 ----------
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

# ---------- 目标名解析：名字 → backend 下的模块相对路径 ----------
# 使用相对（backend/ 为基准）路径，便于传给 -pl；每个元素形如 domains/tag 或 commons/web。
resolve_module() {
    local name="$1"
    local candidates=()

    # 顶层域与 commons 直接给出时可省略 backend/ 前缀
    if [ -f "${REPO_ROOT}/backend/${name}/pom.xml" ]; then
        candidates+=("${name}")
    fi

    # 目录名精确匹配（如 tag、auth、web）
    while IFS= read -r pom; do
        local dir="${pom#${REPO_ROOT}/backend/}"
        dir="${dir%/pom.xml}"
        [ "$(basename "${dir}")" = "${name}" ] && candidates+=("${dir}")
    done < <(find "${REPO_ROOT}/backend" -name pom.xml -not -path "*/target/*" -not -path "*/node_modules/*" | sort)

    # 相对路径后缀匹配（如 auth/application、domains/tag/infrastructure）
    while IFS= read -r pom; do
        local dir="${pom#${REPO_ROOT}/backend/}"
        dir="${dir%/pom.xml}"
        case "${dir}" in
            *"${name}") candidates+=("${dir}") ;;
        esac
    done < <(find "${REPO_ROOT}/backend" -name pom.xml -not -path "*/target/*" -not -path "*/node_modules/*" | sort)

    # 去重
    local uniq
    uniq=$(printf '%s\n' "${candidates[@]:-}" | awk 'NF' | sort -u)
    printf '%s\n' "${uniq}"
}

if [ "${LIST_TARGETS}" = true ]; then
    echo "[rebuild-backend] 可传的目标名（也可直接传 backend 下的相对路径）:"
    find "${REPO_ROOT}/backend" -name pom.xml -not -path "*/target/*" -not -path "*/node_modules/*" \
        | sed "s#${REPO_ROOT}/backend/##" | sed 's#/pom.xml$##' | sort | awk -F/ 'NF>0 {print "  " $0}'
    exit 0
fi

BUILD_ARGS=()
TARGET_DESC="全量"

if [ ${#TARGETS[@]} -gt 0 ]; then
    RESOLVED=()
    for name in "${TARGETS[@]}"; do
        name="${name#backend/}"
        name="${name%/}"
        # awk 'NF' 过滤空行：resolve_module 在无命中时会输出一个空串，
        # 不过滤会被当成「命中一个空模块名」，进而拼出空的 -pl 退化成全量构建。
        mapfile -t hits < <(resolve_module "${name}" | awk 'NF')
        if [ ${#hits[@]} -eq 0 ]; then
            echo "✗ 找不到模块: ${name}" >&2
            echo "  用 --list 查看可传的名字（如 tag、auth、content、commons/web）" >&2
            exit 1
        fi
        if [ ${#hits[@]} -gt 1 ]; then
            echo "[rebuild-backend] '${name}' 命中 ${#hits[@]} 个模块，全部加入构建:" >&2
            printf '    %s\n' "${hits[@]}" >&2
        fi
        RESOLVED+=("${hits[@]}")
    done
    # 去重后用逗号拼成 -pl 列表
    PL=$(printf '%s\n' "${RESOLVED[@]}" | awk 'NF' | sort -u | paste -sd, -)
    BUILD_ARGS+=("-pl" "${PL}" "-am")
    TARGET_DESC=$(printf '%s\n' "${RESOLVED[@]}" | awk 'NF' | sort -u | paste -sd' ' -)
fi

if [ "${SKIP_TESTS}" = true ]; then
    # 跳过测试时 JaCoCo 没有执行数据，覆盖率门禁必然失败，一并关掉
    BUILD_ARGS+=("-DskipTests" "-Djacoco.skip=true")
fi

echo "[rebuild-backend] 使用 JAVA_HOME=${JAVA_HOME}"
echo "[rebuild-backend] 使用 MVND=${MVND}"
echo "[rebuild-backend] 构建目标: ${TARGET_DESC}"
[ "${SKIP_TESTS}" = true ] && echo "[rebuild-backend] 已跳过测试与覆盖率门禁"
echo "[rebuild-backend] 开始 clean compile package install ..."

# -T 1：串行构建模块。
# 各 domain 的 *IntegrationTest 均使用 Testcontainers 启动独立 PG/Redis 容器，
# mvnd 默认按 CPU 核数并行构建模块，会同时拉起十几个 Postgres 容器，
# 导致 "Timed out waiting for database system is ready to accept connections" 类
# 误报失败（单模块串行执行则全部通过）。
"${MVND}" -e -s "${SETTINGS}" -f "${POM}" -T 1 clean compile package install "${BUILD_ARGS[@]}"

echo "[rebuild-backend] 构建完成 ✓"
