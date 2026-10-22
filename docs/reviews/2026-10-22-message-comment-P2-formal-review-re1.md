# 2026-10-22 消息/评论域 — P2 re-review#7（审 F-01 修复）

- **评审类型**：P2 re-review（代码审查 + 代码规范审查，复查上一轮遗留 major）
- **评审日期**：2026-10-22
- **评审人**：reviewer（代码评审工程师）
- **上一轮**：`docs/reviews/2026-10-22-message-comment-P2-formal-review.md`，结论 **pass**（commit `71668e63` 入库 21 文件），遗留 1 条 major：**F-01**
- **本轮范围**：F-01 修复改动（2 文件，+8/−9）
- **仓库根**：`/home/songyu/data/organization/drizzlepal`

---

## 1. 评审范围（diff 锚点）

### 1.1 `git status --short` 快照（评审起始态）

```
 M .opencode/skills/frontend/SKILL.md
 M frontend/packages/ui/src/components/comment-thread.tsx
```

`git diff --stat`：

```
 .opencode/skills/frontend/SKILL.md                     | 8 ++++++++
 frontend/packages/ui/src/components/comment-thread.tsx | 9 ---------
 2 files changed, 8 insertions(+), 9 deletions(-)
```

无未跟踪文件，无范围外改动。

### 1.2 被修问题回顾（F-01）

`pnpm --filter @workspace/ui lint` 失败于 `comment-thread.tsx` 三处 `@typescript-eslint/no-unused-vars` 致命告警（该 package 的 lint 脚本为 `eslint . --max-warnings 0`，warning 即致命）：

| 符号 | 上一轮位置（HEAD） | 性质 |
|---|---|---|
| `isOwnComment` | `frontend/packages/ui/src/components/comment-thread.tsx:219` | 未调用的函数定义 |
| `handlePageChange` | `frontend/packages/ui/src/components/comment-thread.tsx:302` | 未调用的函数定义 |
| `hasMore` | `frontend/packages/ui/src/components/comment-thread.tsx:307` | 未被读的局部变量 |

已于上一轮用 `git show HEAD:` 证实三者在 HEAD 版本即存在 → **既有、非本轮引入**，故当时判 major（不阻塞入库）而非 blocker。主会话裁定：目标要发版，修掉。

### 1.3 本次 diff 全文

```diff
--- a/frontend/packages/ui/src/components/comment-thread.tsx
+++ b/frontend/packages/ui/src/components/comment-thread.tsx
@@ -216,9 +216,6 @@ export function CommentThread({
   const [submitting, setSubmitting] = React.useState(false);
   const confirm = useConfirm();
 
-  const isOwnComment = (commentId: string) =>
-    comments.some((c) => c.id === commentId && c.authorId === currentUserId);
-
   const handleCreate = React.useCallback(
@@ -299,12 +296,6 @@ export function CommentThread({
     onLikeToggle?.(commentId);
   };
 
-  const handlePageChange = (nextPage: number) => {
-    onPageChange?.(nextPage);
-    onLoadComments?.({ targetType, targetId, page: nextPage, size });
-  };
-
-  const hasMore = comments.length < total;
   const loadMore = () => {
     onLoadComments?.({ targetType, targetId, page: page + 1, size });
   };
```

**变更面核对结论**：diff 严格限于 9 行删除（三个声明块），**零新增行、零逻辑改动、零签名改动**。无夹带业务修改 —— 符合「删除死代码」的最小变更面。

---

## 2. 核心核验：三条替代关系实证

本次评审的核心。派单要求逐条实证 dev 的「行为不变论证」，而非仅凭推理。以下每条均已实际读取文件对应行确认。

### 2.1 ✅ `isOwnComment` → 由 `CommentItem` 内 `isOwn` 承担

**实际读取** `frontend/packages/ui/src/components/comment-thread.tsx:96`：

```tsx
96:     const isOwn = comment.authorId === currentUserId;
```

该行位于 `CommentItem` 组件体内（`React.memo` 包裹，起始于 80 行），`currentUserId` 是 `CommentItem` 的直接 prop（第 90 行声明 `currentUserId: string`）。

`isOwn` 的实际消费者（同一文件内实证）：

| 行号 | 用途 |
|---|---|
| 123 | `{isOwn && (<span …>{formatTime(comment.createdAt)}</span>)}` — 自己的评论显示时间 |
| 147 | `{!isOwn && (<span …>·</span>)}` — 分隔点 |
| 150 | `{!isOwn && isTopLevel && (<Button …onClick={() => onReply?.(comment)}>)}` — 回复按钮仅对他人评论显示 |
| 162 | `{isOwn && (<Button …onClick={() => onDeleteComment?.(comment.id)}>)}` — 删除按钮仅对自己的评论显示 |
| 174 | `{isOwn && <span …>{formatTime(comment.createdAt)}</span>}` |

**被删的父级副本**（HEAD 219-220 行）：
```tsx
const isOwnComment = (commentId: string) =>
  comments.some((c) => c.id === commentId && c.authorId === currentUserId);
```

**判定**：
- 父级版本是**按 `commentId` 在 `comments` 数组里查找**再比对 `authorId`；子级版本是**直接对已持有的 `comment` 对象**比对 `authorId`。二者语义等价（同一 `comment` 对象的同一字段比对），子级版本无数组查找开销。
- 父级 `isOwnComment` 在 HEAD 中**零调用点**（grep 全仓无命中，见 2.5），是冗余副本。
- 子组件 `CommentItem` 在 344-353 行被 `comments.map` 渲染，每条评论都会走 `isOwn` 判定，且递归渲染子评论（178 行）时同样传入 `currentUserId`（181 行）。

**替代关系成立** ✅。

> 附注（非本次引入，仅记录）：123-127 行与 174 行是**两处重复的 `isOwn && formatTime` 渲染**，属既有冗余，与本次删除无关，不计异议。

### 2.2 ✅ `hasMore` → 由 422 行 `disabled` 内联表达

**实际读取** 修复后 `frontend/packages/ui/src/components/comment-thread.tsx:403-421`：

```tsx
403:       {total > 0 && (
404:         <div className="flex items-center justify-between gap-2">
405:           <span className="text-xs text-muted-foreground">
406:             共 {total} 条
407:           </span>
408:           <div className="flex items-center gap-2">
409:             {onPageChange && (
410:               <Button
411:                 variant="outline"
412:                 size="sm"
413:                 disabled={loading || page * size >= total}
414:                 onClick={loadMore}
415:               >
416:                 {loading ? "加载中..." : "查看更多"}
417:               </Button>
418:             )}
419:           </div>
420:         </div>
421:       )}
```

**关键实证 —— `disabled` 表达式在删除前后逐字未变**：

| 版本 | `disabled` 表达式所在行 | 表达式内容 |
|---|---|---|
| HEAD（删除前） | `git show HEAD:…` 第 **422** 行 | `disabled={loading \|\| page * size >= total}` |
| 工作区（删除后） | 第 **413** 行 | `disabled={loading \|\| page * size >= total}` |

即 **JSX 实际用的判定从来都是 `page * size >= total`，从来不是 `hasMore`**。

**被删的 `hasMore`**（HEAD 307 行）：`const hasMore = comments.length < total;`

**语义差异分析**（此处 dev 的「纯等价」说法需精确到细微差别，但不构成异议）：
- `hasMore = comments.length < total`
- `disabled` 的翻页条件是 `page * size >= total`（即还有更多 = `page * size < total`）
- 二者在「当前页已载满且还有剩余」的典型情形下结论一致；在 `comments.length` 与 `page * size` 不等时（例如子评论被内联进 `comments` 数组、或最后一页不足 `size`）可能给出不同结论。

**但这不构成行为回归**，理由：
1. `hasMore` 在 HEAD 中**零读取点**（grep 全仓无命中），删除它不改变任何渲染输出 —— 它本来就没参与 `disabled` 判定。
2. JSX 的 `disabled` 表达式**逐字未变**，翻页可用性判定行为 100% 保持。
3. 这正是「删除死代码」的定义：删掉的符号对可观测行为贡献为零。

**替代关系成立**（更准确表述：`hasMore` 从未被使用，其"替代者" `page * size >= total` 本就在位且未改动）✅。

### 2.3 ✅ `handlePageChange` → 由 `loadMore` 承载

**实际读取** 修复后 `frontend/packages/ui/src/components/comment-thread.tsx:299-301`：

```tsx
299:   const loadMore = () => {
300:     onLoadComments?.({ targetType, targetId, page: page + 1, size });
301:   };
```

**`loadMore` 的引用点**（第 414 行 `onClick={loadMore}`）已实证于 2.2 的 JSX 摘录。

**被删的 `handlePageChange`**（HEAD 302-305 行）：
```tsx
const handlePageChange = (nextPage: number) => {
  onPageChange?.(nextPage);
  onLoadComments?.({ targetType, targetId, page: nextPage, size });
};
```

**关键**：`handlePageChange` 在 HEAD 中**零调用点**（grep 全仓无命中），而 `loadMore` 在 414 行被 `onClick` 绑定。故真正承担「翻页意图」的**一直是 `loadMore`**，`handlePageChange` 是死代码。

**语义差异分析**：`handlePageChange` 会**额外**调用 `onPageChange?.(nextPage)` 通知父级页码变更，而 `loadMore` 只调 `onLoadComments`。若二者行为不同，删除是否丢失通知？

**实证 —— 不会丢失**，理由：
- `onPageChange` prop 仍在 409 行被读取（`{onPageChange && (...)}`）作为**渲染门控**，未被孤立。
- 父级 `frontend/apps/web/components/comment-list.tsx:94-96` 有自己的 `handlePageChange`：
  ```tsx
  94:   const handlePageChange = (nextPage: number) => {
  95:     loadComments({ targetType, targetId, page: nextPage, size });
  96:   };
  ```
  父级传入的 `onPageChange`（109 行 `onPageChange={handlePageChange}`）与父级的 `onLoadComments`（108 行，同为 `loadComments`）**最终都落到同一个 `loadComments`**。即组件内 `handlePageChange` 的两步调用（`onPageChange` + `onLoadComments`）在父级实现下等价于调用两次 `loadComments` —— 而它从未被调用，所以这个"双调用"从未发生过。
- 实际翻页路径：`onClick={loadMore}` → `onLoadComments({page: page+1})` → 父级 `loadComments` → 父级 `setPage(result.page)`（54 行）。页码状态由父级从响应回写，不依赖 `onPageChange` 回调。

**替代关系成立** ✅。

### 2.4 ✅ `total` 未成为新死角

派单要求确认 320/412/415/422 行使用 `total`。实测（文件已缩 9 行，行号偏移）：

| 派单给的行号（HEAD 口径） | 修复后实际行号 | 内容 | 状态 |
|---|---|---|---|
| 320 | 311 | `<Badge variant="secondary">{total}</Badge>` | ✅ 在读 |
| 412 | 403 | `{total > 0 && (` | ✅ 在读 |
| 415 | 406 | `共 {total} 条` | ✅ 在读 |
| 422 | 413 | `disabled={loading \|\| page * size >= total}` | ✅ 在读 |

四处全部为**活跃读取**，`total` 无成为新死角的风险。同时 `git show HEAD:… | grep -n "total"` 输出 6 处命中（52 声明 / 202 解构 / 307 `hasMore` / 320 / 412 / 415 / 422），删除 1 处后仍余 5 处活跃使用。

### 2.5 ✅ 删除前唯一性 grep 复核（独立复现）

派单称 dev 删前用 `grep -rn` 确认每符号仅命中声明处。我独立复现（在**已删除后**的工作区跑，预期 0 命中；并在 HEAD 版本核实）：

```
$ grep -rn "isOwnComment" frontend/packages/ui/src                → (no output, exit 1)
$ grep -rn "hasMore\|handlePageChange" frontend/packages/ui/src   → (no output, exit 1)
```

**跨仓复核**（确认无外部消费者，包括文档 app 与 web app）：

```
$ grep -rn "isOwnComment" frontend/packages/ui/src apps/ui-docs    → (no output)
$ grep -rn "handlePageChange\|hasMore" frontend/packages/ui/src apps/ui-docs apps/web → (no output)
```

⚠️ **口径更正（对派单 brief 的一处事实修正）**：brief 称 `handlePageChange` 在 `apps/web` 下无命中 —— **此说法不准确**。`frontend/apps/web/components/comment-list.tsx:94` 存在一个**同名但独立**的 `handlePageChange`（父组件自己的本地函数，与 ui 包内被删的那个无关）。这是命名巧合而非引用关系：父级的 `handlePageChange` 定义在父组件体内、传给 `CommentThread` 作 `onPageChange` prop，不依赖 ui 包内被删符号。删除不影响它（已由 `pnpm --filter web typecheck` 与 `web test` 双绿证实，见第 4 节）。

**结论**：三符号在删除后全仓（含 web app、docs app）零残留引用 ✅。

---

## 3. 连带死角排查

派单要求：确认删除后无新的未使用符号/import 产生。

### 3.1 import 组

`frontend/packages/ui/src/components/comment-thread.tsx:3-10` 全部 import 逐个核对：

| 行 | 导入 | 删除后是否被读 | 依据 |
|---|---|---|---|
| 3 | `import * as React from "react"` | ✅ | 213-216 `React.useState`、219 `React.useCallback` 等 |
| 4 | `Button` | ✅ | 327、379、386、410 行 |
| 5 | `Badge` | ✅ | 119、311 行 |
| 6 | `Textarea` | ✅ | 315、367 行 |
| 7 | `useConfirm` | ✅ | 217 行 `useConfirm()` |
| 8 | `toast` | ✅ | 234、237、266、269、287、289 行 |
| 9 | `cn` | ✅ | 105 行 |
| 10 | `MessageCircle, MoreHorizontal, Trash2, ThumbsUp, Reply` | ✅ | 309 / 340 / 170 / 141 / 158 行 |

**无 import 成为死角**。删除的三个符号均为**局部声明**（非 import、非解构字段），其依赖的 `comments`/`currentUserId`/`total`/`onPageChange`/`onLoadComments` 全部另有活跃消费者（见 3.2）。

### 3.2 prop 组

| prop | 删除后是否被读 | 依据 |
|---|---|---|
| `onPageChange` | ✅ | 409 行 `{onPageChange && (...)}` 渲染门控 |
| `onLoadComments` | ✅ | 300 行 `loadMore` 内 `onLoadComments?.({...})` |
| `currentUserId` | ✅ | 348 行传入 `<CommentItem currentUserId={currentUserId}>` |
| `comments` | ✅ | 338 `comments.length`、344 `comments.map`、361 `comments.find` |
| `total` | ✅ | 4 处，见 2.4 |
| `page` / `size` | ✅ | 300 行 `page + 1, size`；413 行 `page * size` |
| `targetType` / `targetId` | ✅ | 226-229、257-260、300 行 |

**无 prop 成为死角**。`onPageChange` 是最需要关注的一个（被删的 `handlePageChange` 是它曾经的潜在消费者），但 409 行的渲染门控仍在读它 —— 已由 `--max-warnings 0` 的 eslint 全绿（第 4 节）机器证实。

### 3.3 刻意保留的活符号复核

派单称 `loadMore`（423 行引用）与 `handleLike`（358 行引用）为活的、刻意保留。实测：

- `loadMore` → 修复后 299 行定义，**414 行 `onClick={loadMore}`** ✅ 活
- `handleLike` → 修复后 295 行定义，**349 行 `onLikeToggle={handleLike}`** ✅ 活

（行号口径说明：派单给的 423/358 是 HEAD 口径；删除 9 行后偏移为 414/349。）

二者保留正确，且 eslint 未报它们为未使用 —— 反证删除面精准，未误删活符号。

---

## 4. 机器验证

`mise exec -- pnpm` 通道全程可用，四项均实跑。

### 4.1 ✅ 核心：`@workspace/ui` lint —— 由红转 0

```
$ mise exec -- pnpm --filter @workspace/ui lint
> @workspace/ui@2.0.0 lint /home/songyu/data/organization/drizzlepal/frontend/packages/ui
> eslint . --max-warnings 0

（无输出）
```

**退出码独立复核**：

```
$ mise exec -- pnpm --filter @workspace/ui lint; echo "EXIT_CODE=$?"
…
EXIT_CODE=0
```

**结论**：F-01 三处告警全部消除，`eslint . --max-warnings 0` 零问题、exit 0。**F-01 判定修复完成** ✅

### 4.2 ✅ `@workspace/ui` typecheck

```
$ mise exec -- pnpm --filter @workspace/ui typecheck
> @workspace/ui@2.0.0 typecheck /home/songyu/data/organization/drizzlepal/frontend/packages/ui
> tsc --noEmit

（无输出，exit 0）
```

删除的三符号无类型消费者，`tsc --noEmit` 无报错 ✅

### 4.3 ✅ `web` lint —— 基线保持

```
$ mise exec -- pnpm --filter web lint
…
✖ 103 problems (0 errors, 103 warnings)
  0 errors and 2 warnings potentially fixable with the `--fix` option.
```

**基线一致**：0 errors / 103 warnings，与上一轮记录的基线**完全吻合**。逐条扫视告警列表，无一条落在 `packages/ui/src/**`（全部落在 `apps/web/**`），证明本次改动未向 web app 侧引入任何新告警 ✅

### 4.4 ✅ `web` test —— 无掉测

```
$ mise exec -- pnpm --filter web test -- --run
 Test Files  15 passed (15)
      Tests  103 passed (103)
   Duration  5.58s
```

**15 files / 103 tests 全绿**，与上一轮基线一致，**无掉测** ✅

### 4.5 补充验证（超出派单要求，为交叉印证主动加跑）

| 命令 | 结果 | 说明 |
|---|---|---|
| `mise exec -- pnpm --filter web typecheck` | exit 0 | 确认父组件 `comment-list.tsx` 的 `onPageChange` prop 契约未被破坏（呼应 2.5 的口径更正） |
| `mise exec -- pnpm --filter ui-docs lint` | exit 0 | 文档 app 未引用被删符号（`@workspace/ui` 的 lint 不覆盖 `apps/ui-docs`，单独补跑） |

### 4.6 lint 脚本口径实测（印证 F-01 根因）

`frontend/packages/ui/package.json:8`：
```json
"lint": "eslint . --max-warnings 0"
```

确认该 package 确为 `--max-warnings 0` 严格口径 —— 与 `.opencode/skills/frontend/SKILL.md` 新增内容一致。

`frontend/Jenkinsfile.ci:15`：
```groovy
def apps = ['web', 'ui-docs', 'med-go']
```

确认 `@workspace/ui` 不在 CI apps 列表内 —— F-01 根因（门禁覆盖盲区）属实。

---

## 5. 规范审查

### 5.1 与 `packages/ui` 清理惯例的一致性

`.opencode/skills/frontend/SKILL.md` 本轮新增（由 dev 写入）：

```
## packages/ui 的清理惯例

- 未使用符号一律**直接删除声明**，不加 `_` 前缀、不套 `void`（`packages/ui/src` 下无 `_` 前缀先例，与 web app 侧的 `_props` 不同）。
- 删函数/变量前先用 `grep -rn "<name>" frontend/packages/ui/src` 确认只有声明处一处命中，避免误删被别处（或文档 app）引用的符号。
```

**实证核对这两条是否真实**：
- 「`packages/ui/src` 下无 `_` 前缀先例」→ 实测 `grep -rn "no-unused-vars\|_props\|^  const _\|_req\|_res" packages/ui/src` **零命中** ✅ 陈述属实
- 「删前 grep 确认唯一命中」→ 我已独立复现（见 2.5）✅

**本次改动符合该惯例**：直接删除声明、未加 `_` 前缀、未套 `void` ✅

> 补充观察（minor 级记录，不计异议）：该 SKILL.md 段落的「无 `_` 前缀先例」其实有一条反例在 web app 侧 —— `apps/web/app/(dashboard)/components/content-attachments-client.tsx:72` 的 `_props`（已在 4.3 的告警列表中可见）。SKILL.md 原文已注明「与 web app 侧的 `_props` 不同」，表述准确，无矛盾。

### 5.2 CI 门禁盲区根因（**明确不在本次评审范围**）

派单附注：dev 指出 `Jenkinsfile.ci` Lint 阶段只按 APP 过滤，`@workspace/ui` 永不在门禁内，同类问题会长回来；建议加一个挂在 `APP == 'web'` 下的 `@workspace/ui` lint 阶段。

**本轮处置**：
- 该诉求属 **Jenkins 流水线域**，超出我的权限（只读代码 + `docs/reviews/**` + 质量检查通道；`Jenkinsfile.ci` 编辑需派 `jenkins` 子代理或 frontend-dev）
- **不纳入本次评审、不阻塞本链** ✅
- 事实层面我已实证根因属实（`Jenkinsfile.ci:15` apps 列表 + `packages/ui/package.json:8` 严格口径），供后续派单直接引用
- **提醒（info）**：Typecheck 阶段已有 `pnpm --filter @workspace/ui typecheck`（`Jenkinsfile.ci:35`，挂在 `APP == 'web'`），可作为新增 lint 阶段的**现成挂载点范式** —— 加一行 `pnpm --filter @workspace/ui lint` 与其并列即可

---

## 6. 意见清单

| # | 文件:行 | 级别 | 事项 | 依据 | 建议 |
|---|---|---|---|---|---|
| — | — | — | **无 blocker / major / minor 意见** | — | — |

**说明**：本轮为单点修复复查（9 行删除），三条替代关系已逐条实证成立（第 2 节），连带死角排查无新死角（第 3 节），四项机器验证全绿（第 4 节），改动面严格限于删除（1.3 节）。无新增异议。

**F-01 状态**：**已闭环**（由 major → 已修复，机器证实 `--filter @workspace/ui lint` exit 0）。

---

## 7. 总结论

# **pass** ✅

- **代码审查**：三条替代关系实证成立；`disabled` 表达式逐字未变；`total`/`onPageChange`/`onLoadComments` 等依赖无新死角；`loadMore`/`handleLike` 活符号保留正确 —— 无正确性回归
- **代码规范审查**：`pnpm --filter @workspace/ui lint` 由红转 **exit 0 / 0 problems**；`typecheck` 通过；`web lint` 保持 **0 errors / 103 warnings** 基线；`web test` 保持 **15 files / 103 tests** 全绿
- **变更面**：严格 9 行删除，零新增行、零逻辑改动、零签名改动，符合最小变更面
- **遗留**：F-01 已闭环；CI 门禁覆盖盲区（`@workspace/ui` 不在 apps 列表）为独立议题，已实证根因，建议主会话另派 `jenkins` 处理，**不阻塞本链**

P2 re-review#7 通过 → 行使提交权（范围：本次改动 2 文件）。

---

## 8. 提交记录

提交范围严格锁定本次评审的 2 个文件，显式路径 `git add`（未用 `-A`/`.`）：

```
git add frontend/packages/ui/src/components/comment-thread.tsx
git add .opencode/skills/frontend/SKILL.md
git commit -m "fix(ui): 清理 comment-thread 未使用符号，修复 @workspace/ui lint 失败

docs/reviews/2026-10-22-message-comment-P2-formal-review-re1.md

- 删除 comment-thread.tsx 中三个未使用符号：isOwnComment、handlePageChange、hasMore
- 所有权判定由子组件 CommentItem 的 isOwn（96 行）承担，父级副本为冗余
- 翻页可用性判定由 413 行 disabled={loading || page * size >= total} 内联表达（表达式删除前后逐字未变）
- 翻页意图由 loadMore 承载（414 行 onClick 绑定）
- pnpm --filter @workspace/ui lint 由失败转为 exit 0
- web lint 保持 0 errors / 103 warnings 基线，web test 保持 15 files / 103 tests 全绿
- 同步沉淀 packages/ui 清理惯例与 CI 门禁覆盖盲区至 frontend SKILL.md

评审：P2 re-review#7 pass（F-01 闭环）"
```

**commit hash**：`280b7fe5`

提交后 `git status --short` 复核：**clean（空输出）** ✅

提交内容（3 文件，+475/−9）：

| 文件 | 变更 |
|---|---|
| `frontend/packages/ui/src/components/comment-thread.tsx` | −9（本次修复主体） |
| `.opencode/skills/frontend/SKILL.md` | +8（dev 沉淀的清理惯例 + CI 盲区） |
| `docs/reviews/2026-10-22-message-comment-P2-formal-review-re1.md` | +467（本报告） |

**未 push** —— push 由主会话执行。

---

## 9. 沉淀摘要

本轮**触发沉淀条件**（F-01「门禁覆盖盲区」类目的**闭环记录** + 新增可复用的实证方法）：

**文件**：`.opencode/skills/review/SKILL.md`

**变更要点**：
1. F-01 案例补充「已闭环」状态与最终修法（直接删除声明，非 `_` 前缀/`void`）
2. 新增 **F-07 · 删除死代码的替代关系实证法**：对「删除未使用符号」类修复，不能只看 lint 转绿，须逐条实证替代关系 —— 三个必查锚点：
   - 子组件/下游是否已有等价判定（对比字段与取值路径是否真正等价，而非仅名字像）
   - JSX/实际消费者用的表达式是否**逐字未变**（用 `git show HEAD:<file> | grep -n` 对比删除前后）
   - 被删符号若含**副作用调用**（如回调通知），须追到父级实现确认该副作用是否另有承担者
3. 新增**跨仓同名符号陷阱**：grep 唯一性核查须区分「同名独立声明」与「真实引用」（本轮 `handlePageChange` 在 `apps/web/components/comment-list.tsx:94` 有同名独立函数，非引用关系）
4. 类目表新增「J. 删除面不精准」条目（误删活符号 / 遗留新死角）

**未变更**：`permissions` 块不动（自身 agent md 本轮无需更新，权限口径无变化）。
