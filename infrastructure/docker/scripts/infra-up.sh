#!/usr/bin/env bash
# 后端开发基础设施统一管理脚本
# 受管服务：postgres-18-ha / redis-7.2-cluster / minio-cluster / elasticsearch-8.15 / nacos-3.1-cluster / kafka-cluster
# 用法：
#   infra-up.sh up      启动全部基础设施（按依赖顺序 + 健康检查）
#   infra-up.sh down    停止全部基础设施
#   infra-up.sh ps      查看基础设施容器状态
#   infra-up.sh health  基础设施健康检查（PG/Redis/MinIO/ES/Nacos/Kafka）
#   infra-up.sh redis-init  初始化 Redis 集群（首次启动后执行一次）
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
DEV_DIR="$(cd "$SCRIPT_DIR/../developments" && pwd)"
ENV_FILE="$DEV_DIR/.env"

# 后端开发所需基础设施，按启动依赖顺序排列
INFRA_SERVICES=(
  postgres-18-ha
  minio-cluster
  redis-7.2-cluster
  elasticsearch-8.15
  nacos-3.1-cluster
  kafka-cluster
  dolphinscheduler
)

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
  octets="$(printf '%s' "$ip" | awk -F. 'NF==4 {print $1"."$2"."$3}')"
  [ -n "$octets" ] && export POSTGRES18_HA_VIRTUAL_IP="${octets}.200"
}

render_templates() {
  set -a; source "$ENV_FILE"; set +a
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

run_one() {
  local action="$1" svc="$2"
  export_runtime_host_env
  docker compose --env-file "$ENV_FILE" -f "$DEV_DIR/$svc.yml" "$action" -d
}

cmd_up() {
  render_templates
  echo "==> 启动后端开发基础设施（共 ${#INFRA_SERVICES[@]} 项）"
  for svc in "${INFRA_SERVICES[@]}"; do
    echo "    - 启动 $svc ..."
    run_one up "$svc" >/dev/null 2>&1 || true
  done
  echo "==> 等待容器就绪（约 15 秒）"
  sleep 15
  cmd_health
}

cmd_down() {
  echo "==> 停止后端开发基础设施"
  for svc in "${INFRA_SERVICES[@]}"; do
    echo "    - 停止 $svc ..."
    run_one down "$svc" >/dev/null 2>&1 || true
  done
  echo "==> 已停止全部基础设施"
}

cmd_ps() {
  echo "==> 基础设施容器状态"
  docker ps --format '{{.Names}}\t{{.Status}}' \
    | grep -E 'dev-pg18-ha|dev-redis72|dev-minio|dev-es|dev-nacos|dev-kafka' \
    | sort || true
}

cmd_health() {
  local fail=0 redis_pass
  # 从统一 env 中读取 redis 密码（脚本本身不 source .env）
  redis_pass="$(sed -n 's/^REDIS72_PASSWORD=//p' "$ENV_FILE" 2>/dev/null | head -n1)"
  echo "==> 基础设施健康检查"

  # PG VIP
  if curl -s -o /dev/null --max-time 3 "http://127.0.0.1:15450" >/dev/null 2>&1 \
     || docker exec dev-pg18-ha-node1 pg_isready -h 127.0.0.1 -p 15450 >/dev/null 2>&1; then
    echo "    [OK] PostgreSQL HA (15450)"
  else
    echo "    [FAIL] PostgreSQL HA (15450)"; fail=1
  fi

  # Redis 7.2 cluster（宿主机可能未装 redis-cli，回退到容器内执行）
  if { redis-cli -p 17379 -a "$redis_pass" cluster info 2>/dev/null \
       || docker exec dev-redis72-node1 redis-cli -p 17379 -a "$redis_pass" cluster info 2>/dev/null; } \
     | grep -q "cluster_state:ok"; then
    echo "    [OK] Redis 7.2 cluster (17379)"
  else
    echo "    [FAIL] Redis 7.2 cluster (17379)"; fail=1
  fi

  # MinIO
  if curl -s -o /dev/null --max-time 3 "http://127.0.0.1:19000/minio/health/live" >/dev/null 2>&1; then
    echo "    [OK] MinIO (19000)"
  else
    echo "    [FAIL] MinIO (19000)"; fail=1
  fi

  # ES
  if curl -s --max-time 5 "http://127.0.0.1:19200/_cluster/health" 2>/dev/null | grep -q '"status":"green"'; then
    echo "    [OK] Elasticsearch (19200, green)"
  else
    echo "    [WARN] Elasticsearch (19200) 非 green，可先忽略"
  fi

  # Nacos
  # 注意: nacos 3.x 已下线 v1 console 健康检查端点(/v1/console/health/readiness)，
  # 该路径现返回 410/404；改用各版本均保留的 operator metrics 端点判断存活。
  if curl -s --max-time 5 "http://127.0.0.1:18948/nacos/v1/ns/operator/metrics" 2>/dev/null | grep -q '"status":"UP"'; then
    echo "    [OK] Nacos (18948)"
  else
    echo "    [WARN] Nacos (18948) 未响应，可先忽略"
  fi

  # Kafka
  if docker exec dev-kafka-node1 /opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server 127.0.0.1:29092 >/dev/null 2>&1; then
    echo "    [OK] Kafka (29092)"
  else
    echo "    [WARN] Kafka (29092) 未响应，可先忽略"
  fi

  # DolphinScheduler
  if curl -s --max-time 10 "http://127.0.0.1:12345/dolphinscheduler/actuator/health" 2>/dev/null | grep -q '"status":"UP"'; then
    echo "    [OK] DolphinScheduler (12345)"
  else
    echo "    [WARN] DolphinScheduler (12345) 未响应，可先忽略"
  fi

  # ES 内核参数提示
  local mmc
  mmc="$(sysctl -n vm.max_map_count 2>/dev/null || echo 0)"
  if [ "$mmc" -lt 262144 ] 2>/dev/null; then
    echo "    [HINT] vm.max_map_count=$mmc < 262144，ES 可能无法启动，请执行：sudo sysctl -w vm.max_map_count=262144"
  fi

  if [ "$fail" -ne 0 ]; then
    echo "==> 部分基础设施未就绪，请检查上方 [FAIL] 项"
    return 1
  fi
  echo "==> 基础设施健康检查通过"
}

cmd_redis_init() {
  echo "==> 初始化 Redis 7.2 集群"
  bash "$SCRIPT_DIR/redis-cluster-init.sh" 7.2
}

case "${1:-}" in
  up)   cmd_up ;;
  down) cmd_down ;;
  ps)   cmd_ps ;;
  health) cmd_health ;;
  redis-init) cmd_redis_init ;;
  *)
    echo "用法: $0 {up|down|ps|health|redis-init}"
    echo "  up      启动全部基础设施（按依赖顺序 + 健康检查）"
    echo "  down    停止全部基础设施"
    echo "  ps      查看基础设施容器状态"
    echo "  health  基础设施健康检查"
    echo "  redis-init 初始化 Redis 集群（首次启动后执行一次）"
    exit 1
    ;;
esac
