#!/bin/bash
#
# 运行指定测试类，并生成该类的独立 HTML 测试报告到 doc/test-report/<模块路径>/<类名>.html
#
# 用法:
#   ./scripts/test-report.sh <TestClassName>
#   ./scripts/test-report.sh "AuthControllerTest,UserAdminControllerTest"   # 同模块单测可批量
#
# 注意:
#   - 脚本会自动定位测试类所属模块；批量传多个类时，必须都在同一个模块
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
BASE=$(cd "$(dirname "$0")/.." && pwd)
cd "$BASE"

IFS=',' read -r -a TEST_CLASSES <<< "$TEST_CLASS"
MODULE=""

resolve_module() {
    local class_name="$1"
    local matches=()
    local match
    while IFS= read -r match; do
        matches+=("$match")
    done < <(find . -path "*/src/test/java/*/${class_name}.java")

    if [ "${#matches[@]}" -eq 0 ]; then
        echo "未找到测试类: $class_name" >&2
        exit 1
    fi

    if [ "${#matches[@]}" -gt 1 ]; then
        echo "测试类名不唯一，请只传同名类中唯一可定位的类: $class_name" >&2
        printf '  - %s\n' "${matches[@]}" >&2
        exit 1
    fi

    match="${matches[0]#./}"
    printf '%s\n' "${match%%/src/test/java/*}"
}

for class_name in "${TEST_CLASSES[@]}"; do
    current_module=$(resolve_module "$class_name")
    if [ -z "$MODULE" ]; then
        MODULE="$current_module"
        continue
    fi
    if [ "$MODULE" != "$current_module" ]; then
        echo "批量运行的测试类必须属于同一个模块: $TEST_CLASS" >&2
        echo "已解析模块冲突: $MODULE vs $current_module" >&2
        exit 1
    fi
done

echo "=== [1/2] 运行测试: $TEST_CLASS ==="
echo "模块: $MODULE"
"$MVND" -e -s settings/settings.xml \
    -f "$MODULE/pom.xml" \
    '-Dapi.version=1.44' \
    "-Dtest=$TEST_CLASS" \
    '-DfailIfNoTests=false' \
    clean test

echo "=== [2/2] 生成 HTML 报告（含输入输出）==="
node scripts/render-test-io-report.mjs "$MODULE" "doc/test-report"

echo
echo "报告: doc/test-report/$MODULE/*.html"
