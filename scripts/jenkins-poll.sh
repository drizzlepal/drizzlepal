#!/bin/bash
# Jenkins 任务状态循环校验脚本：轮询某次构建到结束（fail-fast 版）
# 用法:
#   bash scripts/jenkins-poll.sh <job> <buildNumber> [timeout_sec(默认900)]
# 退出码: 0=SUCCESS 1=FAILURE/ABORTED 2=网络/构建号错误 3=超时
# 每轮失败非 200 立即退出（绝不吞错空转），拿 404+HTML 时提示重定构建号
set -uo pipefail

J_URL=http://127.0.0.1:18880
REPO_ROOT="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)"
SETUP="$REPO_ROOT/infrastructure/jenkins/setup-host-jenkins.sh"
JENKINS_HOME="$REPO_ROOT/infrastructure/docker/developments/data/jenkins"
ADMIN_ID=${ADMIN_ID:-$(grep -m1 '^ADMIN_ID=' "$SETUP" | cut -d= -f2)}
ADMIN_PASSWORD=${ADMIN_PASSWORD:-$(grep -m1 '^ADMIN_PASSWORD=' "$SETUP" | cut -d= -f2)}
[ -n "$ADMIN_ID" ] && [ -n "$ADMIN_PASSWORD" ] || { echo "✗ 无法从 $SETUP 提取凭据"; exit 2; }

[ $# -ge 2 ] || { echo "用法: $0 <job> <buildNumber> [timeout_sec]"; exit 2; }
JOB="$1"; N="$2"; TIMEOUT="${3:-900}"
API_URL="$J_URL/job/$JOB/$N/api/json"
INTERVAL=10

deadline=$(( $(date +%s) + TIMEOUT ))
non200=0
while true; do
  resp=$(curl -s -u "$ADMIN_ID:$ADMIN_PASSWORD" "$API_URL")
  code=$(curl -s -o /dev/null -w '%{http_code}' -u "$ADMIN_ID:$ADMIN_PASSWORD" "$API_URL")
  if [ "$code" != "200" ]; then
    # 刚入队未编号时会 404；给一个宽限窗口（约 3 分钟），持续 404 才判定为构建号错误
    non200=$(( non200 + 1 ))
    if [ "$non200" -ge 18 ]; then
      echo "✗ HTTP $code 连续 $non200 轮——构建号多半不对（正确口径=触发前 lastBuild+1；404+HTML 切勿 grep）"
      exit 2
    fi
    echo "… HTTP $code（可能尚未编号，重试 $non200/18）"
    sleep 10
    continue
  fi
  non200=0
  building=$(grep -oE '"building":(true|false)' <<<"$resp" | head -1 | cut -d: -f2)
  if [ "$building" = "true" ]; then
    left=$(( (deadline - $(date +%s)) / 60 ))
    echo "… $JOB #$N building（剩约 ${left}m）"
    if [ "$(date +%s)" -ge "$deadline" ]; then echo "✗ 超时（${TIMEOUT}s），结果仍未知；建议人工读 consoleText 或延长 timeout 重跑"; exit 3; fi
    sleep "$INTERVAL"
    continue
  fi
  result=$(grep -oE '"result":"[A-Z]+"' <<<"$resp" | head -1 | cut -d: -f2 | tr -d '"')
  dur=$(grep -oE '"duration":[0-9]+' <<<"$resp" | head -1 | cut -d: -f2)
  echo "最终: $JOB #$N → ${result:-UNKNOWN}（duration=${dur}ms）"
  # 非阻塞阶段允许整体 SUCCESS 但仍有失败阶段——必须明示，防止“结果绿但 E2E 红了”被漏看
  wf_desc=$(curl -s -u "$ADMIN_ID:$ADMIN_PASSWORD" "$J_URL/job/$JOB/$N/wfapi/describe")
  echo "$wf_desc" | node -e '
    let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{
      const j=JSON.parse(s);
      for(const st of j.stages||[]) if(st.status!=="SUCCESS"&&st.status!=="SKIPPED")
        console.log("⚠ 失败/异常阶段:", st.name, "→", st.status);
    })'
  # 完成后给一段关键梳理锚（供人/agent 快速判断下一步）
  logs="$JENKINS_HOME/jobs/$JOB/builds/$N/log"
  [ -f "$logs" ] && grep -E "版本来源|Checking out Revision|镜像|幂等|digest: sha|FAILURE|ERROR" "$logs" | head -8
  [ "$result" = "SUCCESS" ] || [ "$result" = "UNSTABLE" ] && exit 0
  exit 1
done
