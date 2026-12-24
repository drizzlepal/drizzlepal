#!/usr/bin/env bash
# prod 基础设施统一操作脚本（管理 infrastructure/docker/deploy/docker-compose.prod.yml）
#
# 用法:
#   ./scripts/up.sh                 交互模式：先选服务，再选操作(up/down/ps/config/logs/status)
#   ./scripts/up.sh up [服务名]      启动某个服务，不带服务名时启动全部
#   ./scripts/up.sh down [服务名]    停止某个服务，不带服务名时停止全部
#   ./scripts/up.sh ps [服务名]      查看某个服务容器状态，不带服务名时显示全部
#   ./scripts/up.sh config [服务名]  校验渲染某个服务 compose（dry-run，不启动）
#   ./scripts/up.sh logs [服务名]    跟踪某个服务日志（logs -f --tail 100）
#   ./scripts/up.sh status [服务名]  容器详情：镜像/状态/健康/端口
#   ./scripts/up.sh up-all           启动全部 prod 服务
#   ./scripts/up.sh down-all         停止全部 prod 服务
#
# 服务名为 docker-compose.prod.yml 中的 service 名，例如 prod-mysql、prod-nacos、prod-postgres 等
#
# 注意：所有容器使用 network_mode: host，直接监听宿主机端口（见 .env.prod），无需 ports 映射。
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOY_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
ENV_FILE="${DEPLOY_DIR}/.env.prod"
COMPOSE_FILE="${DEPLOY_DIR}/docker-compose.prod.yml"

log() { echo "[up] $*"; }
err() { echo "[up] ✗ $*" >&2; }

# 所有受管理的 prod 服务（与 docker-compose.prod.yml 保持一致）
ALL_SERVICES=(
  prod-mysql
  prod-nacos
  prod-postgres
  prod-redis
  prod-minio
  prod-elasticsearch
)

usage() {
  sed -n '2,17p' "$0" | sed 's/^# \{0,1\}//'
}

check_env() {
  if [[ ! -f "${ENV_FILE}" ]]; then
    err "缺少环境文件: ${ENV_FILE}"
    exit 1
  fi
  if [[ ! -f "${COMPOSE_FILE}" ]]; then
    err "缺少 compose 文件: ${COMPOSE_FILE}"
    exit 1
  fi
}

# 校验服务名是否存在于 compose 文件中
valid_service() {
  local svc="$1"
  docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" config --services 2>/dev/null | grep -qx "${svc}"
}

run_compose() {
  # $1 = action (up/down/ps/config/logs/status)，$2..n = 服务名或额外参数
  local action="$1"; shift
  docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" "${action}" "$@"
}

cmd_up() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    svcs=("${ALL_SERVICES[@]}")
  fi
  for svc in "${svcs[@]}"; do
    valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
    log "启动服务: ${svc}"
    run_compose up -d "${svc}"
  done
  log "up 完成: ${svcs[*]}"
}

cmd_down() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    svcs=("${ALL_SERVICES[@]}")
  fi
  for svc in "${svcs[@]}"; do
    valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
    log "停止服务: ${svc}"
    run_compose stop "${svc}"
  done
  log "down 完成: ${svcs[*]}"
}

cmd_ps() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    run_compose ps
  else
    for svc in "${svcs[@]}"; do
      valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
      run_compose ps "${svc}"
    done
  fi
}

cmd_config() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    run_compose config
  else
    for svc in "${svcs[@]}"; do
      valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
      run_compose config --services | grep -qx "${svc}" && log "服务 ${svc} 配置校验通过"
    done
  fi
}

cmd_logs() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    err "logs 需要指定服务名，例如: ./scripts/up.sh logs prod-nacos"
    exit 2
  fi
  for svc in "${svcs[@]}"; do
    valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
    log "跟踪日志: ${svc}"
    run_compose logs -f --tail 100 "${svc}"
  done
}

cmd_status() {
  local svcs=("$@")
  if [[ ${#svcs[@]} -eq 0 ]]; then
    svcs=("${ALL_SERVICES[@]}")
  fi
  for svc in "${svcs[@]}"; do
    valid_service "${svc}" || { err "未知服务: ${svc}"; continue; }
    echo "===== ${svc} ====="
    docker inspect "${svc}" --format \
      'Image:  {{.Config.Image}}
State:   {{.State.Status}} (running={{.State.Running} restarts={{.RestartCount}})
Health:  {{if .State.Health}}{{.State.Health.Status}}{{else}}n/a{{end}}
Ports:   {{range $k, $v := .NetworkSettings.Ports}}{{$k}}→{{range $v}}{{.HostPort}} {{end}}{{end}}' 2>/dev/null \
      || err "容器 ${svc} 不存在或未启动"
    echo
  done
}

# 交互模式
interactive() {
  local svc act sel
  while true; do
    echo "可用服务:"
    local i=1
    for s in "${ALL_SERVICES[@]}"; do
      echo "  $i) $s"
      i=$((i + 1))
    done
    read -r -p "请输入服务编号或服务名(q 取消): " sel || { echo ""; exit 1; }
    case "$sel" in
      q|Q) exit 0 ;;
    esac
    svc=""
    if [[ "$sel" =~ ^[0-9]+$ ]] && [ "$sel" -ge 1 ] && [ "$sel" -le "${#ALL_SERVICES[@]}" ]; then
      svc="${ALL_SERVICES[$((sel - 1))]}"
    else
      for s in "${ALL_SERVICES[@]}"; do
        [ "$s" = "$sel" ] && { svc="$s"; break; }
      done
    fi
    [ -n "$svc" ] || { echo "错误: 无效选择 '$sel'"; continue; }

    echo "对服务 '$svc' 执行操作:"
    echo "  1) up      启动"
    echo "  2) down    停止"
    echo "  3) ps      查看状态"
    echo "  4) config  校验配置"
    echo "  5) logs    跟踪日志"
    echo "  6) status  容器详情"
    echo "  r) 重新选择服务"
    echo "  q) 退出"
    read -r -p "请选择操作: " sel || { echo ""; exit 1; }
    case "$sel" in
      1|up)   cmd_up "$svc" ;;
      2|down) cmd_down "$svc" ;;
      3|ps)   cmd_ps "$svc" ;;
      4|config) cmd_config "$svc" ;;
      5|logs) cmd_logs "$svc" ;;
      6|status) cmd_status "$svc" ;;
      r|R) break ;;
      q|Q) exit 0 ;;
      *) echo "错误: 无效选择 '$sel'" ; continue ;;
    esac
  done
}

main() {
  check_env
  local cmd="${1:-interactive}"
  case "${cmd}" in
    up)
      shift
      cmd_up "$@"
      ;;
    down)
      shift
      cmd_down "$@"
      ;;
    ps)
      shift
      cmd_ps "$@"
      ;;
    config)
      shift
      cmd_config "$@"
      ;;
    logs)
      shift
      cmd_logs "$@"
      ;;
    status)
      shift
      cmd_status "$@"
      ;;
    up-all)
      cmd_up "${ALL_SERVICES[@]}"
      ;;
    down-all)
      cmd_down "${ALL_SERVICES[@]}"
      ;;
    interactive|-h|--help|help|"")
      usage
      if [[ "${cmd}" == "interactive" || -z "${cmd}" ]]; then
        interactive
      fi
      ;;
    *)
      err "未知命令: ${cmd}"
      usage >&2
      exit 2
      ;;
  esac
}

main "$@"