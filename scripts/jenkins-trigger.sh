#!/bin/bash
# Jenkins 任务调度脚本：前置检查 + crumb + buildWithParameters 触发
# 用法:
#   bash scripts/jenkins-trigger.sh <job> [KEY=value ...]
# 示例:
#   bash scripts/jenkins-trigger.sh frontend-release-web RELEASE_VERSION=2.0.59
#   bash scripts/jenkins-trigger.sh deploy-frontend-web IMAGE_TAG=2.0.59 APP=web
# 输出最后一行: TARGET=<目标构建号>；供 jenkins-poll.sh 使用
set -euo pipefail

J_URL=http://127.0.0.1:18880
SETUP="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)/infrastructure/jenkins/setup-host-jenkins.sh"
# 只从 setup 脚本提取凭据变量，不整表 source（避免触发其启动逻辑）
ADMIN_ID=${ADMIN_ID:-$(grep -m1 '^ADMIN_ID=' "$SETUP" | cut -d= -f2)}
ADMIN_PASSWORD=${ADMIN_PASSWORD:-$(grep -m1 '^ADMIN_PASSWORD=' "$SETUP" | cut -d= -f2)}
[ -n "$ADMIN_ID" ] && [ -n "$ADMIN_PASSWORD" ] || { echo "✗ 无法从 $SETUP 提取凭据"; exit 1; }
JAR="/tmp/opencode/.jenkins-trigger.$$"
trap 'rm -f "$JAR"' EXIT

[ $# -ge 1 ] || { echo "用法: $0 <job> [KEY=v ...]"; exit 2; }
JOB="$1"; shift

# 1) 前置：Jenkins 可达 + 目标 job 队列空闲 + lastBuild 非 building
login_code=$(curl -s -o /dev/null -w '%{http_code}' -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/login")
[ "$login_code" = "200" ] || { echo "✗ Jenkins 不可达 (/login=$login_code)"; exit 1; }

NON200=$(curl -s -o /dev/null -w '%{http_code}' -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/job/$JOB/api/json")
[ "$NON200" = "200" ] || { echo "✗ job 不存在: $JOB (/api=$NON200)"; exit 1; }

LAST=$(curl -s -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/job/$JOB/lastBuild/api/json" | grep -o '"building":true' || true)
if [ -n "$LAST" ]; then echo "✗ $JOB lastBuild 仍在 building，先等或改用其它 job"; exit 1; fi

QUEUE=$(curl -s -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/queue/api/json" | grep -o '"id"' | wc -l || true)
if [ "${QUEUE:-0}" -gt 0 ]; then echo "⚠ 队列非空（$QUEUE 条），可能与其它构建互锁（继续但不阻断）"; fi

PREV=$(curl -s -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/job/$JOB/lastBuild/api/json" | grep -o '"number":[0-9]*' | head -1 | cut -d: -f2 || echo 0)
TARGET=$(( ${PREV:-0} + 1 ))

# 2) crumb（与 POST 同一 cookie jar，否则 403）
CRUMB=$(curl -s -c "$JAR" -u "$ADMIN_ID:$ADMIN_PASSWORD" \
  "$J_URL/crumbIssuer/api/xml?xpath=concat(//crumbRequestField,%22:%22,//crumb)")
[ -n "$CRUMB" ] || { echo "✗ crumb 为空"; exit 1; }

# 3) 触发：参数化 job 一律 buildWithParameters，成功=201
POST_URL="$J_URL/job/$JOB/buildWithParameters"
PARAMS=""
for kv in "$@"; do PARAMS="$PARAMS --data-urlencode ${kv}"; done
code=$(curl -s -b "$JAR" -c "$JAR" -u "$ADMIN_ID:$ADMIN_PASSWORD" -H "$CRUMB" \
  -X POST $PARAMS -o /dev/null -w '%{http_code}' "$POST_URL")
if [ "$code" != "201" ]; then
  echo "✗ 触发失败 HTTP $code（注意: 只传部分参数会 400/500，deploy-backend 必须同时 SERVICE+IMAGE_TAG）"
  exit 1
fi

echo "✓ 已入队 $JOB（prev=#$PREV）"
echo "TARGET=$TARGET"
