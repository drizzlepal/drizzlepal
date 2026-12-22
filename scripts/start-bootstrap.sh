#!/bin/bash
# ======================================================================
# 启动 DrizzlePal 单体 Bootstrap 服务（用于本地测试）
# ======================================================================
# 用法:
#   bash scripts/start-bootstrap.sh          # 前台启动，按 Ctrl-C 停止
#   bash scripts/start-bootstrap.sh -d       # 后台启动，输出到 nohup.out
#   bash scripts/start-bootstrap.sh -k       # 停止后台运行的 Bootstrap 服务
#   bash scripts/start-bootstrap.sh --check  # 仅检查依赖和端口，不启动
#   BACKEND_ENV_FILE=backend/.env.prod bash scripts/start-bootstrap.sh -d  # 使用 prod 基础设施配置
# ======================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BACKEND_DIR="$ROOT_DIR/backend"
ENV_FILE="${BACKEND_ENV_FILE:-$BACKEND_DIR/.env}"
BOOTSTRAP_MODULE="$BACKEND_DIR/bootstrap"

# ---- Java 17 路径（mise 管理的 liberica-17）----
JAVA17_HOME="${JAVA17_HOME:-/home/songyu/data/mise/installs/java/liberica-17.0.16+12}"
MVDN="${MVDN:-/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd}"

# ---- Bootstrap 监听端口（从 .env 读取，缺省 9005）----
BOOTSTRAP_PORT="${GATEWAY_SERVER_PORT:-9005}"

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

# ---- 加载 .env 环境变量（排除注释和空行）----
load_env() {
  if [ ! -f "$ENV_FILE" ]; then
    err "环境文件不存在: $ENV_FILE"
    exit 1
  fi
  while IFS='=' read -r key value; do
    key="$(echo "$key" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//')"
    value="$(echo "$value" | sed 's/^[[:space:]]*//;s/[[:space:]]*$//;s/^"//;s/"$//')"
    case "$key" in
      ''|\#*) continue ;;
    esac
    if [ -n "$key" ]; then
      export "$key=$value"
    fi
  done < "$ENV_FILE"
}

# ---- 检查 Java 17 ----
check_java() {
  if [ ! -d "$JAVA17_HOME" ]; then
    err "Java 17 未找到: $JAVA17_HOME（请设置 JAVA17_HOME 环境变量）"
    exit 1
  fi
  export JAVA_HOME="$JAVA17_HOME"
  log "JAVA_HOME=$JAVA_HOME"
  java -version 2>&1 | head -1
}

# ---- 检查 mvnd ----
check_mvnd() {
  if [ ! -x "$MVDN" ]; then
    err "mvnd 未找到: $MVDN（请设置 MVDN 环境变量）"
    exit 1
  fi
  log "MVDN=$MVDN"
}

# ---- 检查端口是否被占用 ----
check_port() {
  if command -v ss >/dev/null 2>&1; then
    if ss -tlnp 2>/dev/null | grep -q ":${BOOTSTRAP_PORT} "; then
      err "端口 ${BOOTSTRAP_PORT} 已被占用，请先停止占用进程"
      ss -tlnp | grep ":${BOOTSTRAP_PORT} " || true
      exit 1
    fi
  elif command -v netstat >/dev/null 2>&1; then
    if netstat -tlnp 2>/dev/null | grep -q ":${BOOTSTRAP_PORT} "; then
      err "端口 ${BOOTSTRAP_PORT} 已被占用"
      exit 1
    fi
  fi
  log "端口 ${BOOTSTRAP_PORT} 可用"
}

# ---- 编译 bootstrap 及其上游依赖（跳过测试）----
compile() {
  log "编译 bootstrap 及上游依赖（跳过测试）..."
  # 从 backend 根目录用 reactor 构建，确保 message-infrastructure 等上游模块从源码构建
  "$MVDN" -s "$BACKEND_DIR/settings/settings.xml" -f "$BACKEND_DIR/pom.xml" \
    -pl :drizzlepal-bootstrap -am \
    -Dmaven.test.skip=true clean install -q
  log "编译安装完成"
}

# ---- 启动 Bootstrap ----
start_bootstrap() {
  log "启动 DrizzlepalApplication (profile=monolith, port=${BOOTSTRAP_PORT}) ..."

  if [ "$MODE" = "daemon" ]; then
    nohup "$MVDN" -s "$BACKEND_DIR/settings/settings.xml" -f "$BACKEND_DIR/pom.xml" \
      -pl :drizzlepal-bootstrap \
      spring-boot:run \
      -Dspring-boot.run.jvmArguments="-Dspring.profiles.active=monolith" \
      > "$ROOT_DIR/nohup-bootstrap.out" 2>&1 &
    echo $! > "$ROOT_DIR/bootstrap.pid"
    log "已后台启动 (PID=$(cat "$ROOT_DIR/bootstrap.pid")), 日志: $ROOT_DIR/nohup-bootstrap.out"
    return 0
  fi

  # 前台启动
  exec "$MVDN" -s "$BACKEND_DIR/settings/settings.xml" -f "$BACKEND_DIR/pom.xml" \
    -pl :drizzlepal-bootstrap \
    spring-boot:run \
    -Dspring-boot.run.jvmArguments="-Dspring.profiles.active=monolith"
}

# ---- 停止 Bootstrap ----
stop_bootstrap() {
  local killed=0

  # 优先用保存的 PID 停止
  if [ -f "$ROOT_DIR/bootstrap.pid" ]; then
    local pid
    pid="$(cat "$ROOT_DIR/bootstrap.pid" 2>/dev/null)"
    if [ -n "$pid" ] && kill -0 "$pid" 2>/dev/null; then
      log "停止进程 PID=$pid ..."
      kill "$pid" 2>/dev/null || true
      # 等待最多 10s 让进程退出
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
    rm -f "$ROOT_DIR/bootstrap.pid"
  fi

  # 兜底：按端口查找并杀死 Bootstrap 进程
  if command -v ss >/dev/null 2>&1; then
    local port_pids
    port_pids="$(ss -tlnp 2>/dev/null | grep ":${BOOTSTRAP_PORT} " | grep -oP 'pid=\K[0-9]+' || true)"
    for pid in $port_pids; do
      if kill -0 "$pid" 2>/dev/null; then
        log "通过端口 ${BOOTSTRAP_PORT} 发现并停止进程 PID=$pid ..."
        kill "$pid" 2>/dev/null || true
        sleep 1
        kill -0 "$pid" 2>/dev/null && kill -9 "$pid" 2>/dev/null || true
        killed=1
      fi
    done
  fi

  if [ "$killed" -eq 1 ]; then
    log "✅ Bootstrap 服务已停止"
  else
    log "未发现运行中的 Bootstrap 服务 (端口 ${BOOTSTRAP_PORT})"
  fi
  rm -f "$ROOT_DIR/nohup-bootstrap.out"
}

# ---- 健康检查 ----
health_check() {
  local url="http://127.0.0.1:${BOOTSTRAP_PORT}/v3/api-docs/swagger-config"
  log "等待服务启动并健康检查: $url"
  local i=0
  while [ "$i" -lt 60 ]; do
    if curl -sf "$url" >/dev/null 2>&1; then
      log "✅ 服务已就绪: $url"
      return 0
    fi
    i=$((i + 1))
    sleep 1
  done
  err "服务启动超时，未在 60s 内就绪"
  return 1
}

# ======================================================================
# 主流程
# ======================================================================
load_env
# 单体模式强制 monolith（覆盖 .env 中的 microservice）
export SPRING_PROFILES_ACTIVE=monolith
export GATEWAY_SERVER_PORT="${BOOTSTRAP_PORT}"

check_java
check_mvnd

if [ "$MODE" = "kill" ]; then
  stop_bootstrap
  exit 0
fi

if [ "$MODE" = "check" ]; then
  check_port
  log "依赖检查通过，可启动"
  exit 0
fi

check_port
compile

if [ "$MODE" = "daemon" ]; then
  start_bootstrap
  # 后台模式下也做简易健康检查
  sleep 3
  health_check || true
else
  start_bootstrap
fi
