#!/bin/bash
#
# 运行指定测试类，并生成该类的独立 HTML 测试报告到 doc/test-reports/<类名>.html
#
# 用法:
#   ./scripts/test-report.sh <TestClassName>
#   ./scripts/test-report.sh "AuthControllerTest,UserAdminControllerTest"   # 单测可批量
#
# 注意:
#   - 集成测试必须一次只传一个类（容器端口冲突）
#   - 每次运行会 clean，清掉旧的 surefire XML，因此报告只含本次测试
#   - -Dapi.version=1.44 解决 Testcontainers docker-java 与 Docker 29 的 API 兼容问题
set -euo pipefail

TEST_CLASS="$1"
if [ -z "${TEST_CLASS:-}" ]; then
    echo "用法: $0 <TestClassName>" >&2
    exit 1
fi

JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12
export JAVA_HOME
MVND=/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd
MODULE=domains/auth/infrastructure
BASE=$(cd "$(dirname "$0")/.." && pwd)
cd "$BASE"

echo "=== [1/2] 运行测试: $TEST_CLASS ==="
"$MVND" -e -s settings/settings.xml \
    -f "$MODULE/pom.xml" \
    '-Dapi.version=1.44' \
    "-Dtest=$TEST_CLASS" \
    '-DfailIfNoTests=false' \
    clean test

echo "=== [2/2] 生成 HTML 报告（含输入输出）==="
node scripts/render-test-io-report.mjs "$MODULE" "doc/test-reports"

echo
echo "报告: $MODULE/doc/test-reports/*.html"
