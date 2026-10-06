#!/usr/bin/env bash
# 开发环境统一操作脚本
# 用法:
#   dev.sh                 不带参数进入交互模式: 先选服务, 再选操作(up/down/ps/config)
#   dev.sh up [服务名]      启动某个服务, 不带服务名时交互式从列表中选择
#   dev.sh down [服务名]    停止并移除某个服务
#   dev.sh ps [服务名]      查看某个服务的容器状态
#   dev.sh config [服务名]  校验渲染某个服务 compose
#   dev.sh logs [服务名]    跟踪某个服务日志 (logs -f --tail 100)
#   dev.sh up-all           启动 developments 下全部服务
#   dev.sh down-all         停止 developments 下全部服务
# 服务名为 developments/ 下的 yml 文件基名, 例如 etcd-3.5、redis-insight
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
ENV_FILE="$DEV_DIR/.env"

# 检测本机默认路由网卡、实绑 IP、以及本机 IP 所在 /24 网段的 .200，并导出。
#
# .env 里的 MINIO_HOST_IP / POSTGRES18_HA_VIRTUAL_IP 是"某次网络"的快照：WSL 重启换网段
# （192.168.0.102 -> 192.168.1.11、eth0 -> eth2）后，MinIO grid 会因
# "local host () not found in cluster setup" 起不来，keepalived 会因
# "Unknown interface" 绑不上 VIP。这里以当前默认路由为准覆盖，.env 保留为检测失败的兜底。
export_runtime_host_env() {
  local iface="" ip="" octets=""
  iface="$(ip -4 route show default 2>/dev/null \
    | awk '{for(i=1;i<NF;i++) if($i=="dev"){print $(i+1); exit}}')" || iface=""
  [ -n "$iface" ] || return 0
  ip="$(ip -4 -o addr show dev "$iface" 2>/dev/null \
    | awk '{split($4,a,"/"); print a[1]; exit}')" || ip=""
  [ -n "$ip" ] || return 0

  export MINIO_HOST_IP="$ip"
  export KEEPALIVED_IFACE="$iface"
  # dev 环境统一取本网段 .200，沿用原设计
  octets="$(printf '%s' "$ip" | awk -F. 'NF==4 {print $1"."$2"."$3}')"
  [ -n "$octets" ] && export POSTGRES18_HA_VIRTUAL_IP="${octets}.200"
}

run() {
  local action="$1" file="$2"
  shift 2
  local compose_file
  if [[ "$file" == app/* ]]; then
    compose_file="$DEV_DIR/$file.yml"
  else
    compose_file="$DEV_DIR/$file.yml"
  fi
  export_runtime_host_env
  docker compose --env-file "$ENV_FILE" -f "$compose_file" "$action" "$@"
}

# 把模板文件 (.tpl) 用 .env 中的变量渲染成实际配置文件（Docker Compose 不会
# 展开挂载文件内部的 ${VAR}，必须由脚本预处理）。
render_templates() {
  set -a; source "$ENV_FILE"; set +a
  # 必须在 source 之后：网卡/IP 可能已随网络变化，检测值覆盖 .env 快照
  export_runtime_host_env
  local tpl out
  for tpl in \
    "$DEV_DIR/postgres/18-ha/haproxy.cfg.tpl" \
    "$DEV_DIR/postgres/18-ha/keepalived.conf.tpl" \
    "$DEV_DIR/mysql/8.0-mgr/proxysql.cnf.tpl" \
    "$DEV_DIR/nexus3/nexus.properties.tpl"; do
    [ -f "$tpl" ] || continue
    out="${tpl%.tpl}"
    perl -pe 's/\$\{(\w+)\}/$ENV{$1}/g' "$tpl" > "$out"
  done
}

# 扫描 developments 目录收集全部服务(按名称排序), 结果写入全局数组 SERVICES
collect_services() {
  SERVICES=()
  local f base
  # 收集根目录下的 yml
  while IFS= read -r f; do
    base="$(basename "$f" .yml)"
    SERVICES+=("$base")
  done < <(find "$DEV_DIR" -maxdepth 1 -name '*.yml' | sort)
  # 收集 app/ 子目录下的 yml
  while IFS= read -r f; do
    base="$(basename "$f" .yml)"
    SERVICES+=("app/$base")
  done < <(find "$DEV_DIR/app" -maxdepth 1 -name '*.yml' 2>/dev/null | sort)
  [ "${#SERVICES[@]}" -gt 0 ] || { echo "错误: $DEV_DIR 下没有找到任何服务"; exit 1; }
}

# 未提供服务名时打印编号列表并让用户选择, 选中的名字写入全局变量 PICKED
pick_service() {
  local i=1 s sel found
  echo "可用服务:"
  for s in "${SERVICES[@]}"; do
    echo "  $i) $s"
    i=$((i + 1))
  done
  read -r -p "请输入编号或服务名(q 取消): " sel || { echo ""; exit 1; }
  case "$sel" in
    q|Q) exit 0 ;;
  esac
  PICKED=""
  if [[ "$sel" =~ ^[0-9]+$ ]] && [ "$sel" -ge 1 ] && [ "$sel" -le "${#SERVICES[@]}" ]; then
    PICKED="${SERVICES[$((sel - 1))]}"
  else
    for s in "${SERVICES[@]}"; do
      [ "$s" = "$sel" ] && { PICKED="$s"; break; }
    done
  fi
  [ -n "$PICKED" ] || { echo "错误: 无效选择 '$sel'"; exit 1; }
}

resolve_service() {
  collect_services
  if [ -n "${2:-}" ]; then
    local s
    for s in "${SERVICES[@]}"; do
      [ "$s" = "$2" ] && { echo "$2"; return; }
    done
    echo "错误: 服务 '$2' 不存在, 可用: ${SERVICES[*]}" >&2
    exit 1
  fi
  pick_service
  echo "$PICKED"
}

# 不带命令时进入交互模式: 先选服务, 再选操作, 循环直到用户退出
interactive() {
  collect_services
  local svc act sel
  while true; do
    pick_service
    svc="$PICKED"
    while true; do
      echo "对服务 '$svc' 执行操作:"
      echo "  1) up      启动"
      echo "  2) down    停止并移除"
      echo "  3) ps      查看状态"
      echo "  4) config  校验配置"
      echo "  5) logs    跟踪日志 (logs -f --tail 100)"
      echo "  r) 重新选择服务"
      echo "  q) 退出"
      read -r -p "请选择操作: " sel || { echo ""; exit 1; }
      case "$sel" in
        1|up) act=up ;;
        2|down) act=down ;;
        3|ps) act=ps ;;
        4|config) act=config ;;
        5|logs) act=logs ;;
        r|R) break ;;
        q|Q) exit 0 ;;
        *) echo "错误: 无效选择 '$sel'"; continue ;;
      esac
      if [ "$act" = up ]; then
        render_templates
      fi
      if [ "$act" = logs ]; then
        run logs "$svc" -f --tail 100
      elif [ "$act" = up ]; then
        run up "$svc" -d
      else
        run "$act" "$svc"
      fi
      break
    done
  done
}

case "${1:-interactive}" in
  up)
    SVC="$(resolve_service "$@")"
    render_templates
    run up "$SVC" -d
    ;;
  down)
    SVC="$(resolve_service "$@")"
    run down "$SVC"
    ;;
  ps)
    SVC="$(resolve_service "$@")"
    run ps "$SVC"
    ;;
  config)
    SVC="$(resolve_service "$@")"
    run config "$SVC"
    ;;
  logs)
    SVC="$(resolve_service "$@")"
    run logs "$SVC" -f --tail 100
    ;;
  up-all)
    render_templates
    for f in "$DEV_DIR"/*.yml; do
      [ -e "$f" ] || continue
      export_runtime_host_env
      docker compose --env-file "$ENV_FILE" -f "$f" up -d || echo "WARN: failed to bring up $f"
    done
    for f in "$DEV_DIR/app"/*.yml; do
      [ -e "$f" ] || continue
      export_runtime_host_env
      docker compose --env-file "$ENV_FILE" -f "$f" up -d || echo "WARN: failed to bring up $f"
    done
    ;;
  down-all)
    for f in "$DEV_DIR"/*.yml; do
      [ -e "$f" ] || continue
      export_runtime_host_env
      docker compose --env-file "$ENV_FILE" -f "$f" down || echo "WARN: failed to bring down $f"
    done
    for f in "$DEV_DIR/app"/*.yml; do
      [ -e "$f" ] || continue
      export_runtime_host_env
      docker compose --env-file "$ENV_FILE" -f "$f" down || echo "WARN: failed to bring down $f"
    done
    ;;
  interactive)
    interactive
    ;;
  *)
    echo "未知命令: $1"
    exit 1
    ;;
esac
