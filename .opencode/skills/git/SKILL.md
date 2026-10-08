---
name: git
description: Git operations in this monorepo — subtree-based multi-repo layout, how to tell whether a subtree is in sync, pushing via scripts/subtree-push.sh, searching history (log -S / blame / git grep), Chinese filename quoting, and safe recovery (restore / stash / reflog). Use when the user mentions git, push, 推送, 子树, subtree, 远程仓库, 远端, branch, 分支, rebase, merge, 冲突, 冲突解决, revert, 回滚, blame, 提交历史, or asks whether changes are pushed/synced.
---

# Git 操作（本仓库）

> **提交动作请走已有的 `git-commit` skill**（`frontend|backend|infrastructure/.opencode/skills/git-commit/`，关键词「提交/commit」，中文 conventional commit）。本 skill 只管查询、推送、历史、恢复。

## 一、仓库拓扑：一个 monorepo + 三个子树

根仓库 `master`，通过 `git subtree` 把三个目录**同时**维护成独立仓库：

| 目录 | remote | Gitea 分支 |
|---|---|---|
| （根，单仓库） | `origin` | 本地 `master` → 远端 `main` |
| `backend/` | `gitea-backend` | `main` |
| `frontend/` | `gitea-frontend` | `main` |
| `infrastructure/` | `gitea-infra` | `main` |

另有 `gitea-agentic` → `drizzlepal/agentic`。全部指向本地 Gitea `http://127.0.0.1:13080`，**没有配置任何公网 remote，也没有 submodule / LFS**。

三个子树最初由 `git subtree add` 引入（历史里能看到 `Add 'backend/' from commit …` 形态的 merge commit），**子树分支与根分支历史不同源**。

### 关键推论

- **改了 `backend/` 下的文件，必须推两次**：根仓库一次、`backend` 子树一次。
- **一个提交可能同时横跨多个子树**（改了 `backend/Jenkinsfile.release` 和 `frontend/Jenkinsfile.release` 就是），`git log -1 -- backend` 和 `git log -1 -- frontend` 会返回**同一个 sha**——这不代表只改了一个目录。
- 子树分出来的历史与根不同源，所以 `git rev-list master...gitea-backend/main` 这种对比**毫无意义**（数字是两侧总提交数，不是差距）。别用它判断"推没推"。

## 二、怎么判断子树是否已同步（可靠的那一种）

比对 **tree hash** 而不是 commit：monorepo 里该目录的 tree，等于远端分支的 tree 就是同步的。

```bash
git fetch gitea-backend main
mt=$(git rev-parse "HEAD:backend")        # monorepo 侧该目录的 tree
rt=$(git rev-parse "FETCH_HEAD^{tree}")   # 远端分支的 tree
[ "$mt" = "$rt" ] && echo "已同步" || echo "落后，需要 subtree push"
```

根仓库直接用上游计数：

```bash
git rev-list --left-right --count master...origin/master | awk '{print "领先 "$1" / 落后 "$2}'
```

## 三、推送：一律走 `scripts/subtree-push.sh`

**不要手写 `git subtree split` / `git push <remote> <tmp>`**，脚本已封装且会清理临时分支。

```bash
bash scripts/subtree-push.sh                    # 根 + 三个子树全部（默认）
bash scripts/subtree-push.sh backend            # 只推 backend 子树
bash scripts/subtree-push.sh infrastructure      # 只推 infrastructure 子树
bash scripts/subtree-push.sh all -f             # 强制（仅最后手段）
```

输出是 `✓ … 已推送` / `✗ … 推送失败`，最后打印 `全部完成 🎉`。**要检查每一行，别只看退出码**（脚本 `set -e` 但 push 失败被 `if` 吞掉了，不会中断）。

注意：

- `git subtree split` 会重放该目录的全部历史，**大目录下明显偏慢**，属正常，不是卡死。
- 临时分支 `tmp-subtree-<prefix>` 由脚本 `git branch -D` 清理；若脚本中途被打断，手动 `git branch | grep tmp-subtree` 确认并删掉。
- `-f` / `--force` **只在确认远端是坏数据时用**，常规同步永远不需要。

## 四、查历史与搜代码

```bash
git log --oneline -10                       # 近期风格（写 commit message 前必看）
git log --oneline -20 -- backend/            # 只看某目录
git log -p --follow -- <file>                # 单文件演进
git log -S"<关键词>" --oneline                # 代码增删过该字符串的提交
git log -G"<正则>" --oneline                  # 按正则匹配 diff 内容
git blame -L 140,150 -- backend/.../File.java
git grep -n "pattern" HEAD -- backend/        # 在某个 commit 的树里搜
git diff --stat HEAD~3                        # 最近 3 个提交改了什么
```

`git grep` 比 `grep -r` 快得多，且自动尊重 `.*ignore`。

## 五、`git status` / diff 读法

```bash
git status --porcelain        # 机器可读，第一列=暂存区状态 第二列=工作区
git status --short            # 人读
git diff --cached --stat      # 已暂存的
git diff --stat               # 未暂存的
```

本仓库的两个噪音源（**都是有意跟踪的，不要随手删**）：

- `frontend/apps/med-go/.swc/plugins/…`（2.6M SWC 编译缓存，已入库，会随构建变化）
- `infrastructure/vscode-plugin/shfmt_v3.13.0_linux_amd64`（3.0M 二进制）

若 `git status` 里大量出现 `.swc` 变动，说明有人跑过 med-go 构建；确认不是自己改的就**不要 add**。

### 中文文件名会被 git 引号+八进制转义

```
"docs/med-go/\346\214\202\345\217\267..."
```

- `git status` / `git ls-files` / `git diff` 都会这样显示，**不是文件损坏**。
- 对这类路径做命令行操作时用 `git <cmd> -- "-*"` 或直接整段引号包裹；需要还原可读形式加 `git -c core.quotepath=false ls-files docs/`。
- 没有 `.gitattributes`，换行与二进制判定走 git 默认。

## 六、恢复

```bash
git restore --staged <path>      # 取消暂存（保留改动）
git restore <path>               # 丢弃未暂存改动（不可逆）
git stash push -m "wip" / git stash pop   # 临时收起
git reflog                       # 找回误操作前的 HEAD（默认 90 天）
git reset --hard <sha>           # ⚠ 已共享的提交绝不用
```

`reflog` 是兜底：`reset --hard` 或误删分支后，`git reflog` 里能找到之前的位置。

## 七、红线

1. **不主动 commit / push**——除非用户明确说了「提交」「推送」。
2. **不 rebase 已共享的历史**，不改已推送的提交。
3. **不用 `-f` / `--force`** 除非用户明确要求并已知晓后果。
4. **不改 remote、不改分支配置、不动 `git config`**。
5. 提交前必看 `git log --oneline -10` 对齐既有风格；提交文案用中文 conventional commit（交给 `git-commit` skill）。
6. 只 stage 本次改动相关文件——**不要 `git add -A` 一把梭**，除非工作区里的改动确实全属同一主题。
7. 提交前用 `git diff --cached` 复核一遍，确认没有把密钥、日志、临时 cookie jar、构建产物误带进去。

## 八、快速自检清单

```bash
git status --short                          # 有什么没提交
git log --oneline -5                        # 风格
git fetch gitea-backend main && \
  [ "$(git rev-parse HEAD:backend)" = "$(git rev-parse FETCH_HEAD^{tree})" ] && echo 同步 || echo 未同步
bash scripts/subtree-push.sh                # 推送
```
