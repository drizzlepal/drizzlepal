#!/bin/bash
# drizzlepal 基建 agent 的唯一操作通道（子命令分发）。所有 docker 生命周期/日志/健康检查都从这里走。
# 用法: bash scripts/infra.sh <command> [args…]
# 子命令：
#   ps [过滤词]                          docker ps（表格输出）
#   status <容器>                        inspect：镜像/状态/健康/端口
#   logs <容器> [行数=80]                 docker logs --tail
#   restart <容器…> | start | stop       容器生命周期
#   exec <容器> <只读命令…>               白名单探活（ls/cat/head/tail/grep/ps/df/du/stat/date/curl/psql…）
#   compose-up [--no-deps] <file.yml…>   compose up -d（默认 --wait，失败降级）
#   compose-restart <file.yml…>
#   compose-down <file.yml…> confirm     破坏性：必须带 confirm
# 退出码: 0 成功 / 1 拒绝或失败 / 2 用法错误
# 硬红线（脚本内强制）: 禁止 docker rm/rmi/system prune/volume；exec 仅只读
set -uo pipefail

REPO_ROOT="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)"
DEPLOY_DIR="$REPO_ROOT/infrastructure/docker/developments"
ENV_FILE="$DEPLOY_DIR/.env"

log() { echo "[infra] $*"; }
err() { echo "[infra] ✗ $*" >&2; }

container_exists() { docker ps -a --format '{{.Names}}' 2>/dev/null | grep -qx "$1"; }

compose_file_ok() {
  local f; f="$(basename "$1")"
  [ -f "$DEPLOY_DIR/$f" ] || { err "compose 文件不存在: $DEPLOY_DIR/$f"; return 1; }
  case "$f" in
    *.yml|*.yaml) return 0 ;;
    *) err "仅允许 .yml/.yaml compose 文件: $f"; return 1 ;;
  esac
}

# exec 只读白名单（首词）与禁词黑名单
exec_allowed_first() {
  case "$1" in
    ls|cat|head|tail|grep|ps|df|du|stat|date|uptime|whoami|uname|wc|curl|psql) return 0 ;;
    *) return 1 ;;
  esac
}
exec_blocked_word() {
  case "$1" in
    rm|mv|dd|mkfs|chmod|chown|chattr|kill|pkill|truncate) return 0 ;;
    *) return 1 ;;
  esac
}
# psql 只允许出现只读语句锚点
psql_check() {
  case "$*" in
    *SELECT*|*SHOW*|*"\\d"*|*"\\l"*|*"\\dt"*) return 0 ;;
    *UPDATE*|*DELETE*|*DROP*|*INSERT*|*TRUNCATE*|*ALTER*)
      err "psql 仅允许只读语句"; return 1 ;;
    *) err "psql 缺只读锚点（SELECT/SHOW/\\d…）"; return 1 ;;
  esac
}

cmd_ps() {
  if [ $# -ge 1 ]; then
    docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}' | grep -i "$1"
  else
    docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}'
  fi
}

cmd_status() {
  local c="$1"
  docker inspect "$c" --format 'Image:  {{.Config.Image}}
State:   {{.State.Status}} (running={{.State.Running}} restarts={{.RestartCount}})
Health:  {{if .State.Health}}{{.State.Health.Status}}{{else}}n/a{{end}}
Ports:   {{range $k, $v := .NetworkSettings.Ports}}{{$k}}→{{range $v}}{{.HostPort}} {{end}}{{end}}'
}

cmd_logs() {
  local c="$1" n="${2:-80}"
  case "$n" in ''|*[!0-9]*) err "行数必须是数字: $n"; exit 2 ;; esac
  docker logs --tail "$n" "$c"
}

cmd_restart() { docker restart "$@" || exit 1; log "已重启: $*"; }

cmd_compose_up() {
  local flag="" has_file=0 files=() args=() a
  for a in "$@"; do
    if [ "$a" = "--no-deps" ]; then flag="--no-deps"
    else files+=("$a"); has_file=1
    fi
  done
  [ "$has_file" = 1 ] || { err "需要至少一个 compose 文件名"; exit 2; }
  for a in "${files[@]}"; do
    compose_file_ok "$a" || exit 1
    args+=(-f "$DEPLOY_DIR/$(basename "$a")")
  done
  docker compose --env-file "$ENV_FILE" "${args[@]}" $flag up -d --wait 2>/dev/null || \
    docker compose --env-file "$ENV_FILE" "${args[@]}" $flag up -d
  log "compose up 完成: ${files[*]}"
}

cmd_compose_restart() {
  local args=() a
  for a in "$@"; do compose_file_ok "$a" || exit 1; args+=(-f "$DEPLOY_DIR/$(basename "$a")"); done
  docker compose --env-file "$ENV_FILE" "${args[@]}" restart
  log "compose restart 完成: $*"
}

cmd_compose_down() {
  local confirm=0 files=() args=() a
  for a in "$@"; do
    if [ "$a" = "confirm" ]; then confirm=1
    else files+=("$a")
    fi
  done
  [ "$confirm" = 1 ] || { err "compose down 是破坏性动作：必须追加字面参数 confirm"; exit 1; }
  [ ${#files[@]} -ge 1 ] || { err "需要至少一个 compose 文件名"; exit 2; }
  for a in "${files[@]}"; do compose_file_ok "$a" || exit 1; args+=(-f "$DEPLOY_DIR/$(basename "$a")"); done
  docker compose --env-file "$ENV_FILE" "${args[@]}" down
  log "compose down 完成: ${files[*]}（容器已停，数据卷未动）"
}

cmd_exec() {
  local c="$1"; shift
  container_exists "$c" || { err "容器不存在: $c"; exit 1; }
  exec_allowed_first "$1" || { err "exec 首个命令不在只读白名单: $1"; exit 1; }
  local w
  for w in "$@"; do
    if exec_blocked_word "$w"; then err "exec 参数含禁用词: $w"; exit 1; fi
  done
  if [ "$1" = "psql" ] && ! psql_check "$@"; then exit 1; fi
  docker exec "$c" "$@"
}

show_help() {
  sed -n '/^# 子命令：/,/^# 退出码/p' "$0" | cut -c3-
}

# ── 分发 ──────────────────────────────────────────────────
[ $# -ge 1 ] || { show_help; exit 2; }
CMD="$1"; shift

# 参数级硬红线：任何位置出现这些词直接拒
for w in "$CMD" "$@"; do
  case "$w" in
    rm|rmi|prune|volume|-v|--rm|--prune|-f|--force) err "硬红线拒绝（docker 删除/强制类参数或词）: $w"; exit 1 ;;
  esac
done

case "$CMD" in
  help|--help|-h) show_help; exit 0 ;;
  ps)             cmd_ps "$@" ;;
  status)         [ $# -ge 1 ] || { err "status <容器>"; exit 2; }; cmd_status "$1" ;;
  logs)           [ $# -ge 1 ] || { err "logs <容器> [行数]"; exit 2; }; cmd_logs "$@" ;;
  restart)        [ $# -ge 1 ] || { err "restart <容器…>"; exit 2; }; cmd_restart "$@" ;;
  start|stop)     [ $# -ge 1 ] || { err "$CMD <容器…>"; exit 2; }; docker "$CMD" "$@" || exit 1; log "$CMD 完成: $*" ;;
  compose-up)     cmd_compose_up "$@" ;;
  compose-restart) [ $# -ge 1 ] || { err "compose-restart <file…>"; exit 2; }; cmd_compose_restart "$@" ;;
  compose-down)   cmd_compose_down "$@" ;;
  exec)           [ $# -ge 2 ] || { err "exec <容器> <命令…>"; exit 2; }; cmd_exec "$@" ;;
  *)              err "未知命令: $CMD"; show_help >&2; exit 2 ;;
esac
