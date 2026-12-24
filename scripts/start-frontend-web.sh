#!/bin/bash
# ======================================================================
# 启动/停止 DrizzlePal 前端 Web 应用（Next.js apps/web）
# ======================================================================
# 用法:
#   bash scripts/start-frontend-web.sh              # 前台启动，按 Ctrl-C 停止
#   bash scripts/start-frontend-web.sh -d           # 后台启动，日志写 nohup-frontend-web.out
#   bash scripts/start-frontend-web.sh -k           # 停止后台运行的前端服务
#   bash scripts/start-frontend-web.sh --check      # 仅检查依赖和端口，不启动
# ======================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
FRONTEND_WEB_DIR="$ROOT_DIR/frontend/apps/web"
PID_FILE="$ROOT_DIR/frontend-web.pid"
LOG_FILE="$ROOT_DIR/nohup-frontend-web.out"

# ---- 前端开发服务器端口（从 package.json dev:test 读取：10003）----
FRONTEND_PORT="${FRONTEND_PORT:-10003}"

MODE="start"
if [ "${1:-}" = "-d" ] || [ "${1:-}" = "--daemon" ]; then
  MODE="daemon"
elif [ "${1:-}" = "--check" ]; then
  MODE="check"
elif [ "${1:-}" = "-k" ] || [ "${1:-}" = "--kill" ]; then
  MODE="kill"
fi

log() { echo "[$(date '+%H:%M:%S')] $*"; }
err() { echo "[$(date '+%H:%M:%S')] ERROR: $*" >&2; }

# ---- 检查 pnpm ----
check_pnpm() {
  if ! command -v pnpm >/dev/null 2>&1; then
    err "pnpm 未安装或不在 PATH 中"
    exit 1
  fi
  local pnpm_version
  pnpm_version="$(pnpm --version 2>/dev/null || echo unknown)"
  log "pnpm version: $pnpm_version"
}

# ---- 检查 Node ----
check_node() {
  if ! command -v node >/dev/null 2>&1; then
    err "node 未安装或不在 PATH 中"
    exit 1
  fi
  local node_version
  node_version="$(node --version 2>/dev/null || echo unknown)"
  log "node version: $node_version"
}

# ---- 检查端口是否被占用 ----
check_port() {
  if command -v ss >/dev/null 2>&1; then
    if ss -tlnp 2>/dev/null | grep -q ":${FRONTEND_PORT} "; then
      err "端口 ${FRONTEND_PORT} 已被占用，请先停止占用进程"
      ss -tlnp | grep ":${FRONTEND_PORT} " || true
      exit 1
    fi
  elif command -v netstat >/dev/null 2>&1; then
    if netstat -tlnp 2>/dev/null | grep -q ":${FRONTEND_PORT} "; then
      err "端口 ${FRONTEND_PORT} 已被占用"
      exit 1
    fi
  fi
  log "端口 ${FRONTEND_PORT} 可用"
}

# ---- 检查 node_modules 是否存在 ----
check_node_modules() {
  if [ ! -d "$FRONTEND_WEB_DIR/node_modules" ]; then
    err "node_modules 不存在: $FRONTEND_WEB_DIR/node_modules"
    err "请先执行: pnpm install（在仓库根目录）"
    exit 1
  fi
  log "node_modules 已就绪"
}

# ---- 停止前端服务 ----
stop_frontend_web() {
  local killed=0

  # 优先用保存的 PID 停止
  if [ -f "$PID_FILE" ]; then
    local pid
    pid="$(cat "$PID_FILE" 2>/dev/null)"
    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
      log "停止进程 PID=$pid ..."
      kill "$pid" 2>/dev/null || true
      local i=0
      while [ "$i" -lt 10 ] && kill -0 "$pid" 2>/dev/null; do
        sleep 1
        i=$((i + 1))
      done
      if kill -0 "$pid" 2>/dev/null; then
        log "进程未退出，强制杀死 PID=$pid ..."
        kill -9 "$pid" 2>/dev/null || true
      fi
      killed=1
    fi
    rm -f "$PID_FILE"
  fi

  # 兜底：按端口查找并杀死 next dev 进程
  if command -v ss >/dev/null 2>&1; then
    local port_pids
    port_pids="$(ss -tlnp 2>/dev/null | grep ":${FRONTEND_PORT} " | grep -oP 'pid=\K[0-9]+' || true)"
    for pid in $port_pids; do
      if kill -0 "$pid" 2>/dev/null; then
        log "通过端口 ${FRONTEND_PORT} 发现并停止进程 PID=$pid ..."
        kill "$pid" 2>/dev/null || true
        sleep 1
        kill -0 "$pid" 2>/dev/null && kill -9 "$pid" 2>/dev/null || true
        killed=1
      fi
    done
  fi

  # 再兜底：按进程名查找 next dev
  local next_pids
  next_pids="$(pgrep -f 'next dev' 2>/dev/null || true)"
  for pid in $next_pids; do
    if kill -0 "$pid" 2>/dev/null; then
      log "发现 next dev 进程 PID=$pid，停止 ..."
      kill "$pid" 2>/dev/null || true
      sleep 1
      kill -0 "$pid" 2>/dev/null && kill -9 "$pid" 2>/dev/null || true
      killed=1
    fi
  done

  if [ "$killed" -eq 1 ]; then
    log "✅ 前端 Web 服务已停止"
  else
    log "未发现运行中的前端 Web 服务 (端口 ${FRONTEND_PORT})"
  fi
  rm -f "$LOG_FILE"
}

# ---- 健康检查 ----
health_check() {
  local url="http://127.0.0.1:${FRONTEND_PORT}/"
  log "等待前端服务启动并健康检查: $url"
  local i=0
  while [ "$i" -lt 60 ]; do
    if curl -sf "$url" >/dev/null 2>&1; then
      log "✅ 前端服务已就绪: $url"
      return 0
    fi
    i=$((i + 1))
    sleep 1
  done
  err "前端服务启动超时，未在 60s 内就绪"
  return 1
}

# ---- 启动前端服务 ----
start_frontend_web() {
  log "启动 Next.js dev server (port=${FRONTEND_PORT}) ..."

  if [ "$MODE" = "daemon" ]; then
    # -C 锚定 frontend 工作区：仓库根目录下执行时，pnpm 会把 deploy/web/standalone
    # 里同名 web 包也匹配进 --filter，导致 recursive run 失败（那里没有 node_modules）
    nohup pnpm -C "$ROOT_DIR/frontend" --filter web dev:test \
      > "$LOG_FILE" 2>&1 &
    echo $! > "$PID_FILE"
    log "已后台启动 (PID=$(cat "$PID_FILE")), 日志: $LOG_FILE"
    return 0
  fi

  # 前台启动
  exec pnpm -C "$ROOT_DIR/frontend" --filter web dev:test
}

# ======================================================================
# 主流程
# ======================================================================
check_pnpm
check_node

if [ "$MODE" = "kill" ]; then
  stop_frontend_web
  exit 0
fi

check_port
check_node_modules

if [ "$MODE" = "check" ]; then
  log "依赖检查通过，可启动"
  exit 0
fi

start_frontend_web
