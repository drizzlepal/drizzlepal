#!/usr/bin/env bash
# 初始化 / 检查 prod 基础设施数据目录及属主权限
#
# 用法:
#   ./scripts/data-dirs.sh init    创建所有数据目录，并修正需要非 root 用户运行的服务的数据目录属主
#   ./scripts/data-dirs.sh check   只读检查目录是否存在、属主是否正确、父目录是否可穿越
#
# 为什么需要单独处理属主:
#   - PostgreSQL 容器内进程以 postgres(999:999) 运行
#   - MySQL 容器内 mysqld 以 mysql(999:999) 运行
#   - Elasticsearch 容器内进程以 elasticsearch(1000:1000) 运行
#   - ProxySQL / Redis / MinIO 容器内进程以 root 运行，只需要目录存在
#   如果这些目录被宿主普通用户或 root 误改属主，容器启动会报 Permission denied。

set -euo pipefail

SCRIPT_DIR=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
DEPLOY_DIR=$(cd "${SCRIPT_DIR}/.." && pwd)
DATA_DIR="${DEPLOY_DIR}/data"

# 需要权限穿越的父目录（非 root 容器用户需要 r-x）
PARENT_DIRS=(
  "data"
  "data/mysql"
  "data/postgres"
  "data/redis"
  "data/mysql-mgr"
  "data/proxysql"
  "data/pg18-ha"
  "data/redis72"
  "data/minio"
  "data/es"
)

# 数据目录清单：路径|期望uid|递归检查子目录（"-" 表示容器内以 root 运行，不强制属主）
# 注意：
#   - 只强制 uid（属主），不强制 gid：容器 makedir 时 gid 可能是 root(0) 或默认组
#   - PostgreSQL 由 root entrypoint 创建 <node>/18 目录，真正的 PGDATA 是 <node>/18/docker，
#     因此递归属主检查只针对 18/docker
SPECS=(
  "mysql-mgr/node1|999|"
  "mysql-mgr/node2|999|"
  "mysql-mgr/node3|999|"
  "proxysql|-|"
  "pg18-ha/node1|999|18/docker"
  "pg18-ha/node2|999|18/docker"
  "redis72/node1|-|"
  "redis72/node2|-|"
  "redis72/node3|-|"
  "redis72/node4|-|"
  "redis72/node5|-|"
  "redis72/node6|-|"
  "minio/node1|-|"
  "minio/node2|-|"
  "minio/node3|-|"
  "minio/node4|-|"
  "minio/node5|-|"
  "minio/node6|-|"
  "es/node1|1000|"
  "es/node2|1000|"
  "es/node3|1000|"
  "es/node4|1000|"
  "es/node5|1000|"
  "es/node6|1000|"
  # 单节点 deploy compose（docker-compose.prod.yml）使用的数据目录
  "mysql/single|999|"
  "postgres/single|-|"
  "redis/single|999|"
  "minio/single|-|"
  "es/single|1000|"
)

usage() {
  sed -n '2,12p' "$0" | sed 's/^# \{0,1\}//'
}

require_sudo() {
  if [[ "${EUID}" -eq 0 ]]; then
    "$@"
  else
    sudo "$@"
  fi
}

do_init() {
  echo "[data-dirs] 初始化数据目录: ${DATA_DIR}"

  # 1) 创建目录（以当前用户创建，避免所有目录变成 root 属主）
  mkdir -p "${DATA_DIR}"
  for rel in "${PARENT_DIRS[@]}"; do
    mkdir -p "${DEPLOY_DIR}/${rel}"
  done
  for spec in "${SPECS[@]}"; do
    IFS='|' read -r rel _uid _sub <<< "${spec}"
    mkdir -p "${DEPLOY_DIR}/data/${rel}"
  done

  # 2) 父目录放开穿越权限（755），防止 umask 077 导致非 root 容器无法进入
  for rel in "${PARENT_DIRS[@]}"; do
    require_sudo chmod 755 "${DEPLOY_DIR}/${rel}"
  done

  # 3) 修正需要指定属主的数据目录（递归，避免历史残留文件仍属于错误用户）
  for spec in "${SPECS[@]}"; do
    IFS='|' read -r rel uid _sub <<< "${spec}"
    if [[ "${uid}" == "-" ]]; then
      continue
    fi
    local dir="${DEPLOY_DIR}/data/${rel}"
    require_sudo chown -R "${uid}:${uid}" "${dir}"
    require_sudo chmod 755 "${dir}"
    echo "[data-dirs] 已修正属主 ${uid}:${uid} -> data/${rel}"
  done

  echo "[data-dirs] 初始化完成"
}

do_check() {
  local issues=0

  echo "[data-dirs] 检查数据目录: ${DATA_DIR}"

  if [[ ! -d "${DATA_DIR}" ]]; then
    echo "[FAIL] 缺少目录: data"
    echo "[data-dirs] 检查失败: 1 项异常，请执行 ./scripts/data-dirs.sh init 修复"
    return 1
  fi

  # 父目录需要 other 可执行权限，其他 uid 的容器进程才能穿越
  for rel in "${PARENT_DIRS[@]}"; do
    local dir="${DEPLOY_DIR}/${rel}"
    if [[ ! -d "${dir}" ]]; then
      echo "[FAIL] 缺少目录: ${rel}"
      issues=$((issues + 1))
      continue
    fi
    local mode
    mode=$(stat -c '%a' "${dir}")
    if (( (8#${mode} & 0001) == 0 )); then
      echo "[FAIL] 父目录缺少 other 穿越权限(x): ${rel} (当前 ${mode}，期望 755)"
      issues=$((issues + 1))
    fi
  done

  for spec in "${SPECS[@]}"; do
    IFS='|' read -r rel uid sub <<< "${spec}"
    local dir="${DEPLOY_DIR}/data/${rel}"
    if [[ ! -d "${dir}" ]]; then
      echo "[FAIL] 缺少目录: data/${rel}"
      issues=$((issues + 1))
      continue
    fi

    local mode
    mode=$(stat -c '%a' "${dir}")
    if (( (8#${mode} & 0200) == 0 )); then
      echo "[FAIL] 目录不可写: data/${rel} (当前 ${mode})"
      issues=$((issues + 1))
    fi

    if [[ "${uid}" == "-" ]]; then
      continue
    fi

    local actual_uid
    actual_uid=$(stat -c '%u' "${dir}")
    if [[ "${actual_uid}" != "${uid}" ]]; then
      echo "[FAIL] 属主 uid 不匹配: data/${rel} (当前 uid=${actual_uid}，期望 uid=${uid})"
      issues=$((issues + 1))
      continue
    fi

    # 递归检查实际数据子目录的 uid，避免部分文件属主错误
    local check_dir="${dir}"
    if [[ -n "${sub}" ]]; then
      if [[ -d "${dir}/${sub}" ]]; then
        check_dir="${dir}/${sub}"
      else
        continue
      fi
    fi
    local bad
    bad=$(find "${check_dir}" ! -uid "${uid}" -print -quit 2>/dev/null || true)
    if [[ -n "${bad}" ]]; then
      local bad_uid
      bad_uid=$(stat -c '%u' "${bad}")
      echo "[FAIL] 子项属主 uid 不匹配: ${bad#${DEPLOY_DIR}/} (当前 uid=${bad_uid}，期望 uid=${uid})"
      issues=$((issues + 1))
    fi
  done

  if [[ "${issues}" -gt 0 ]]; then
    echo "[data-dirs] 检查失败: ${issues} 项异常，请执行 ./scripts/data-dirs.sh init 修复"
    return 1
  fi

  echo "[data-dirs] 检查通过: 全部数据目录存在且权限正确"
}

main() {
  local cmd="${1:-}"
  case "${cmd}" in
    init)
      do_init
      do_check
      ;;
    check)
      do_check
      ;;
    -h|--help|help|"")
      usage
      ;;
    *)
      echo "[data-dirs] 未知命令: ${cmd}" >&2
      usage >&2
      exit 2
      ;;
  esac
}

main "$@"
