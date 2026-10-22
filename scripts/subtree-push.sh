#!/bin/bash
# 一键推送单仓库 + 各子树到本地 Gitea
# 用法:
#   ./scripts/subtree-push.sh              # 推送全部 origin(单仓库) + backend/infrastructure/frontend 子树
#   ./scripts/subtree-push.sh backend      # 只推 backend 子树
#   ./scripts/subtree-push.sh all -f       # 全部, 并强制推送(-f)
set -e

ROOT="$(git rev-parse --show-toplevel)"
cd "$ROOT"

# 子树定义: <prefix> <remote> <远程分支>
SUB_TREES=( "backend:gitea-backend:main" "infrastructure:gitea-infra:main" "frontend:gitea-frontend:main" )
MONO_REMOTE="origin"
MONO_REMOTE_BRANCH="main"     # 本地上游分支（与远端同名）
GITEA_BRANCH="main"           # Gitea 默认分支

FORCE=""
ARG="${1:-all}"
if [ "$2" = "-f" ] || [ "$1" = "-f" ]; then FORCE="--force"; fi
case "$ARG" in
  -*|--*) ARG="all";;       # 第一个参数是 -f 之类
esac

push_subtree() {
  local prefix="$1" remote="$2" branch="$3"
  local tmp="tmp-subtree-${prefix}"
  echo ">>> 子树 [$prefix] → $remote ($branch)"
  git subtree split -q --prefix="$prefix" "$MONO_REMOTE_BRANCH" -b "$tmp"
  if git push $FORCE "$remote" "$tmp:$branch"; then
    echo "    ✓ $prefix 已推送"
  else
    echo "    ✗ $prefix 推送失败(可选 -f 强制)"
  fi
  git branch -D "$tmp" >/dev/null 2>&1 || true
}

push_monorepo() {
  echo ">>> 单仓库 → $MONO_REMOTE ($MONO_REMOTE_BRANCH)"
  if git push $FORCE "$MONO_REMOTE" "$MONO_REMOTE_BRANCH:$GITEA_BRANCH"; then
    echo "    ✓ 单仓库已推送"
  else
    echo "    ✗ 单仓库推送失败(可选 -f 强制)"
  fi
}

case "$ARG" in
  all)
    push_monorepo
    for t in "${SUB_TREES[@]}"; do
      push_subtree "${t%%:*}" "$(echo "$t" | cut -d: -f2)" "$(echo "$t" | cut -d: -f3)"
    done
    ;;
  backend|infrastructure|frontend)
    t="$(echo "${SUB_TREES[@]}" | tr ' ' '\n' | grep "^${ARG}:" || true)"
    if [ -z "$t" ]; then echo "未知子树: $ARG"; exit 1; fi
    push_subtree "${t%%:*}" "$(echo "$t" | cut -d: -f2)" "$(echo "$t" | cut -d: -f3)"
    ;;
  *)
    echo "用法: $0 [all|backend|infrastructure|frontend] [-f]"
    exit 1
    ;;
esac

echo "全部完成 🎉"