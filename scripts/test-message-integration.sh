#!/bin/bash
# ======================================================================
# DrizzlePal 前端-后端消息领域集成测试脚本
# ======================================================================
# 用法:
#   bash scripts/test-message-integration.sh
#
# 测试流程：
#   1. 登录获取访问令牌
#   2. 查询未读消息总数
#   3. 分页查询我的消息
#   4. 查询评论列表
#   5. 发表评论
#   6. 评论点赞/取消
#   7. 查询通知偏好
#   8. 更新通知偏好
# ======================================================================
set -euo pipefail

BACKEND_BASE="http://127.0.0.1:9005"
FRONTEND_BASE="http://127.0.0.1:10003"

# 测试账号（需与后端预置数据一致，可通过环境变量覆盖）
TEST_USER="${TEST_USER:-admin}"
TEST_PASS="${TEST_PASS:-Admin@123456}"

PASS_COUNT=0
FAIL_COUNT=0

log()  { echo "[$(date '+%H:%M:%S')] $*"; }
pass() { PASS_COUNT=$((PASS_COUNT + 1)); echo "  ✅ $*"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); echo "  ❌ $*"; }

assert_http() {
  local desc="$1"
  local expected="$2"
  local actual="$3"
  if [ "$actual" = "$expected" ]; then
    pass "$desc (HTTP $actual)"
  else
    fail "$desc (期望 HTTP $expected，实际 HTTP $actual)"
  fi
}

# ---- 步骤1：登录获取 token ----
echo ""
echo "============================================================"
echo "步骤 1：登录获取访问令牌"
echo "============================================================"
LOGIN_RESP=$(curl -s -X POST "$BACKEND_BASE/api/auth/login" \
  -H "Content-Type: application/json" \
  -d "{\"identifier\":\"$TEST_USER\",\"password\":\"$TEST_PASS\",\"deviceType\":\"web\",\"deviceId\":\"integration-test\"}" 2>&1) || true

LOGIN_CODE=$(echo "$LOGIN_RESP" | grep -o '"status":[0-9]*' | grep -o '[0-9]*' || echo "000")
TOKEN=$(echo "$LOGIN_RESP" | grep -o '"accessToken":"[^"]*"' | sed 's/"accessToken":"//;s/"//' || echo "")

if [ -z "$TOKEN" ]; then
  echo "  登录失败，响应: $LOGIN_RESP"
  echo "  尝试使用空 token 继续测试（预期会返回认证错误）"
  TOKEN=""
else
  pass "登录成功，获取到访问令牌 (长度: ${#TOKEN})"
fi

# ---- 步骤2：查询未读消息总数 ----
echo ""
echo "============================================================"
echo "步骤 2：GET /api/message/messages/unread-count"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X GET "$BACKEND_BASE/api/message/messages/unread-count" \
  -H "Authorization: Bearer $TOKEN" 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "查询未读消息总数" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 步骤3：分页查询我的消息 ----
echo ""
echo "============================================================"
echo "步骤 3：GET /api/message/messages?page=1&size=10"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X GET "$BACKEND_BASE/api/message/messages?page=1&size=10" \
  -H "Authorization: Bearer $TOKEN" 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "分页查询我的消息" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 步骤4：查询评论列表 ----
echo ""
echo "============================================================"
echo "步骤 4：GET /api/message/comments?targetType=ARTICLE&targetId=content-004&page=1&size=10"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X GET "$BACKEND_BASE/api/message/comments?targetType=ARTICLE&targetId=content-004&page=1&size=10" \
  -H "Authorization: Bearer $TOKEN" 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "查询评论列表" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 步骤5：发表评论 ----
echo ""
echo "============================================================"
echo "步骤 5：POST /api/message/comments"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X POST "$BACKEND_BASE/api/message/comments" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"targetType":"ARTICLE","targetId":"content-004","content":"集成测试评论"}' 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "发表评论" "201" "$HTTP_CODE"
echo "  响应体: $BODY"

# 提取发表的评论 ID（用于后续点赞/删除测试）
COMMENT_ID=$(echo "$BODY" | grep -o '"id":"[^"]*"' | head -1 | sed 's/"id":"//;s/"//' || echo "")

# ---- 步骤6：评论点赞/取消 ----
echo ""
echo "============================================================"
echo "步骤 6：POST /api/message/comments/{id}/like"
echo "============================================================"
if [ -n "$COMMENT_ID" ]; then
  RESP=$(curl -s -w "\n%{http_code}" -X POST "$BACKEND_BASE/api/message/comments/$COMMENT_ID/like" \
    -H "Authorization: Bearer $TOKEN" 2>&1) || true
  HTTP_CODE=$(echo "$RESP" | tail -1)
  BODY=$(echo "$RESP" | sed '$d')
  assert_http "评论点赞" "200" "$HTTP_CODE"
  echo "  响应体: $BODY"

  # 再次点赞测试取消
  RESP=$(curl -s -w "\n%{http_code}" -X POST "$BACKEND_BASE/api/message/comments/$COMMENT_ID/like" \
    -H "Authorization: Bearer $TOKEN" 2>&1) || true
  HTTP_CODE=$(echo "$RESP" | tail -1)
  BODY=$(echo "$RESP" | sed '$d')
  assert_http "评论取消点赞" "200" "$HTTP_CODE"
  echo "  响应体: $BODY"
else
  echo "  跳过（未获取到评论 ID）"
fi

# ---- 步骤7：查询通知偏好 ----
echo ""
echo "============================================================"
echo "步骤 7：GET /api/message/settings/prefs"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X GET "$BACKEND_BASE/api/message/settings/prefs" \
  -H "Authorization: Bearer $TOKEN" 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "查询通知偏好" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 步骤8：更新通知偏好 ----
echo ""
echo "============================================================"
echo "步骤 8：PUT /api/message/settings/prefs"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X PUT "$BACKEND_BASE/api/message/settings/prefs" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"system":true,"notice":false,"mention":true,"like":true,"commentReply":false}' 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "更新通知偏好" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 步骤9：标单条已读（如果有消息）----
echo ""
echo "============================================================"
echo "步骤 9：POST /api/message/messages/{id}/read（如有消息）"
echo "============================================================"
# 从步骤3的响应中提取第一条消息 ID
MSG_ID=$(echo "$BODY" 2>/dev/null | grep -o '"id":"[^"]*"' | head -1 | sed 's/"id":"//;s/"//' || echo "")
# 注意：$BODY 当前是步骤8的响应，需要重新获取步骤3的响应
MSG_LIST=$(curl -s -X GET "$BACKEND_BASE/api/message/messages?page=1&size=10" \
  -H "Authorization: Bearer $TOKEN" 2>&1) || true
MSG_ID=$(echo "$MSG_LIST" | grep -o '"id":"[^"]*"' | head -1 | sed 's/"id":"//;s/"//' || echo "")
if [ -n "$MSG_ID" ]; then
  RESP=$(curl -s -w "\n%{http_code}" -X POST "$BACKEND_BASE/api/message/messages/$MSG_ID/read" \
    -H "Authorization: Bearer $TOKEN" 2>&1) || true
  HTTP_CODE=$(echo "$RESP" | tail -1)
  BODY2=$(echo "$RESP" | sed '$d')
  assert_http "标单条已读" "200" "$HTTP_CODE"
  echo "  响应体: $BODY2"
else
  echo "  跳过（无未读消息）"
fi

# ---- 步骤10：标全部已读 ----
echo ""
echo "============================================================"
echo "步骤 10：POST /api/message/messages/read-all"
echo "============================================================"
RESP=$(curl -s -w "\n%{http_code}" -X POST "$BACKEND_BASE/api/message/messages/read-all" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '[]' 2>&1) || true
HTTP_CODE=$(echo "$RESP" | tail -1)
BODY=$(echo "$RESP" | sed '$d')
assert_http "标全部已读" "200" "$HTTP_CODE"
echo "  响应体: $BODY"

# ---- 测试总结 ----
echo ""
echo "============================================================"
echo "集成测试总结"
echo "============================================================"
echo "  通过: $PASS_COUNT"
echo "  失败: $FAIL_COUNT"
echo ""

if [ "$FAIL_COUNT" -gt 0 ]; then
  echo "❌ 集成测试未全部通过，请检查失败的接口"
  exit 1
else
  echo "✅ 所有集成测试通过"
  exit 0
fi
