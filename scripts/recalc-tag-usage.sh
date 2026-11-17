#!/bin/bash
# 重新统计标签使用次数：把 tag.usage_count 按「各引用表的引用数之和」重算。
#
# 背景：usage_count 是冗余列，tag-schema.xml 里注释写得很清楚 ——
# 「标签使用次数（各引用表引用数之和）」。但运行期没有任何代码维护它：
# 只有 Liquibase 的 seed/校正 changeset 在迁移时算过一次
# （content-seed.xml 的 content-0045、tool-seed.xml 的 tool-tags seed）。
# 于是通过接口新建内容/绑定标签后，计数会一直是 0（或停在旧值）。
#
# 现在后端也有两条正道（tag 域）：
#   - 定时任务：每日 03:40 按引用域重算（drizzlepal.tag.usage-recalc-cron 可改）
#   - 手动接口：POST /api/admin/tags/recalc-usage
# 走的是 TagReferenceAppPort（各引用域 Dubbo 门面），微服务拆分下同样成立。
# 这个脚本是「后端没重启/没发版、只想立刻校正库里的数」时的等价 SQL 动作。
#
# 统计来源（表存在才算，缺表自动跳过）：
#   content_tag / tool_tag / schedule_tag / organization_tag / setting_tag
#
# 用法：
#   bash scripts/recalc-tag-usage.sh --dry-run    # 只打印差异
#   bash scripts/recalc-tag-usage.sh              # 重算并写库
set -euo pipefail

REPO_ROOT="$(git -C "$(dirname "$0")/.." rev-parse --show-toplevel)"
cd "$REPO_ROOT"

DRY_RUN=false
[[ "${1:-}" == "--dry-run" ]] && DRY_RUN=true

ENV_FILE="${REPO_ROOT}/backend/.env"
if [[ ! -f "${ENV_FILE}" ]]; then
    echo "✗ 找不到 backend/.env" >&2
    exit 1
fi

# shellcheck disable=SC1090
set -a && source "${ENV_FILE}" && set +a

DB_USER="${POSTGRES_ENV_MANAGER_USER:-devuser}"
DB_PASSWORD="${POSTGRES_ENV_MANAGER_PASSWORD:-}"
DB_NAME="${POSTGRES_ENV_DATABASE:-postgres}"
PG_CONTAINER="${PG_CONTAINER:-dev-pg18-ha-node1}"
PG_INNER_PORT="${PG_INNER_PORT:-15440}"

psql_q() {
    if command -v psql >/dev/null 2>&1; then
        PGPASSWORD="${DB_PASSWORD}" psql -h 127.0.0.1 -p "${PG_INNER_PORT}" -U "${DB_USER}" -d "${DB_NAME}" \
            -v ON_ERROR_STOP=1 "$@"
        return
    fi
    if ! docker ps --format '{{.Names}}' | grep -qx "${PG_CONTAINER}"; then
        echo "✗ 本机没有 psql，也没找到容器 ${PG_CONTAINER}" >&2
        exit 1
    fi
    docker exec -e PGPASSWORD="${DB_PASSWORD}" "${PG_CONTAINER}" \
        psql -h 127.0.0.1 -p "${PG_INNER_PORT}" -U "${DB_USER}" -d "${DB_NAME}" -v ON_ERROR_STOP=1 "$@"
}

CANDIDATES=(content_tag tool_tag schedule_tag organization_tag setting_tag)
IN_LIST=$(printf "'%s'," "${CANDIDATES[@]}")
IN_LIST="${IN_LIST%,}"
EXISTING=$(psql_q -tAc "select tablename from pg_tables where schemaname='public' and tablename in (${IN_LIST})" 2>/dev/null | tr -d ' ' | paste -sd' ' - || true)

if [[ -z "${EXISTING}" ]]; then
    echo "✗ 一个引用表都没找到（期望其中之一：${CANDIDATES[*]}）" >&2
    exit 1
fi

UNION=""
for table in ${EXISTING}; do
    UNION+="SELECT tag_id FROM ${table} UNION ALL "
done
UNION="${UNION%UNION ALL }"

DIFF_SQL="
WITH refs AS (${UNION}),
counts AS (SELECT tag_id, count(*)::int AS cnt FROM refs GROUP BY tag_id)
SELECT t.name, t.usage_count AS stored, coalesce(c.cnt, 0) AS actual
FROM tag t LEFT JOIN counts c ON c.tag_id = t.id
WHERE t.deleted = false AND t.usage_count <> coalesce(c.cnt, 0)
ORDER BY actual DESC, t.name;"

UPDATE_SQL="
WITH refs AS (${UNION}),
counts AS (SELECT tag_id, count(*)::int AS cnt FROM refs GROUP BY tag_id),
target AS (
    SELECT t.id, coalesce(c.cnt, 0) AS cnt
    FROM tag t LEFT JOIN counts c ON c.tag_id = t.id
    WHERE t.deleted = false
)
UPDATE tag t SET usage_count = target.cnt, updated_at = CURRENT_TIMESTAMP
FROM target WHERE t.id = target.id AND t.usage_count <> target.cnt;"

echo "[recalc-tag-usage] 统计来源表：${EXISTING}"
echo "[recalc-tag-usage] 修正前差异（stored=库里值，actual=关联表实际引用数）："
psql_q -c "${DIFF_SQL}"

if [[ "${DRY_RUN}" == true ]]; then
    echo "[recalc-tag-usage] --dry-run：未写库"
    exit 0
fi

echo "[recalc-tag-usage] 写库 ..."
psql_q -c "${UPDATE_SQL}"
echo "[recalc-tag-usage] 修正后剩余差异："
psql_q -c "${DIFF_SQL}"
echo "[recalc-tag-usage] 完成 ✓（tag 域缓存 TTL 60~120s，稍等或刷新页面即可看到新计数）"
