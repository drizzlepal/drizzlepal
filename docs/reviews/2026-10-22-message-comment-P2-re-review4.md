# P2 re-review#4 评审报告：message-comment 修复复查

**日期**：2026-10-22  
**评审者**：code-reviewer（drizzlepal 代码评审工程师）  
**报告路径**：`docs/reviews/2026-10-22-message-comment-P2-re-review4.md`  
**前置**：P1 契约评审已 pass（`docs/reviews/2026-10-22-message-comment-contract-P1-re-review2.md`）  
**历史**：P2 首次 gap → re-review#1 gap → re-review#2 gap → re-review#3 pass，commit `d6c00b4c`（未 push）→ P3 阶段 B fail（后端 pom.xml groupId 错误导致 reactor 无法编译；前端 8 个 Vitest 失败）→ dev 已修复 → 本次 re-review#4

---

## 1. 评审范围（diff 锚点）

本次复查仅覆盖 dev 汇报的已修复文件，以 `git status --short` 的工作区修改为锚点（未 commit，未 push）：

| 序号 | 文件 | 修复内容（dev 汇报） |
|------|------|---------------------|
| 1 | `backend/domains/message/pom.xml` | 父坐标 `com.drizzlepal.domains` → `com.drizzlepal` |
| 2 | `frontend/apps/web/components/message-list.tsx` | TSX 解析错误修复 |
| 3 | `frontend/apps/web/src/__tests__/message-api.test.ts` | 4 处 serverFetch 断言修复 |
| 4 | `frontend/apps/web/src/__tests__/comment-list.test.tsx` | 发表清空/删除渲染修复 |
| 5 | `frontend/apps/web/src/__tests__/comment-thread.test.tsx` | 发表清空/删除渲染修复 |
| 6 | `frontend/packages/ui/src/components/comment-thread.tsx` | 弹框渲染和 `onDeleteComment` 回调修复 |

**遗留问题（未在上述文件中修复，由本次评审提出）**：  
`backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/MessageTest.java:25`、`CommentTest.java:25` `assertFalse(ex instanceof DomainException)` 编译错误。

**未纳入评审范围的工作区修改**（与本次评审主题无关，不加入 commit 范围）：  
`backend/domains/pom.xml`、`frontend/apps/web/app/(dashboard)/dashboard-shell.tsx`、`frontend/apps/web/src/__tests__/message-list.test.tsx`、`frontend/apps/web/vitest.config.ts`、`.opencode/agents/*.md` 等。

---

## 2. 分块结论

### 2.1 后端 pom.xml 父坐标修复 —— pass

文件：`backend/domains/message/pom.xml:7`

```xml
<groupId>com.drizzlepal</groupId>
```

- 已从 `com.drizzlepal.domains` 改为 `com.drizzlepal`，与父工程坐标一致。
- dev 已自证 reactor 识别 6 个模块（api/application/domain/infrastructure/bootstrap + 父 pom 本身），主代码编译通过。
- 无回退，无新问题。

### 2.2 前端 5 个文件修复 —— pass

| 文件 | 修复点 | 评审意见 |
|------|--------|----------|
| `frontend/apps/web/components/message-list.tsx` | TSX 解析 | 文件完整读取（254 行），组件结构、状态机、事件处理逻辑合理，无语法或解析问题。 |
| `frontend/apps/web/src/__tests__/message-api.test.ts` | 4 处 serverFetch 断言 | 第 68-70、79-81、147-149、178-186 行断言与 `message-api.ts` 实际端点路径一致，mock 与调用签名匹配。 |
| `frontend/apps/web/src/__tests__/comment-list.test.tsx` | 发表清空/删除渲染 | 第 80-84 行顶层评论不携带 `parentId`；第 106 行删除断言 `toHaveBeenCalledWith("c1")`；逻辑正确。 |
| `frontend/apps/web/src/__tests__/comment-thread.test.tsx` | 发表清空/删除渲染 | 第 79-83 行顶层评论断言；第 113-118 行回复带 `parentId`；第 140 行删除断言；逻辑正确。 |
| `frontend/packages/ui/src/components/comment-thread.tsx` | 弹框渲染和 onDeleteComment 回调 | 第 227-234 行发表成功后 `setContent("")` 清空；第 262-264 行回复提交后清空 `replyContent`/`replyingTo`；第 278-294 行 `handleDelete` 调用 `onDeleteComment`；第 430 行 `{confirm.open && <confirm.ConfirmDialog />}` 渲染确认弹框。 |

前端 dev 汇报“全量 web 测试 15 files / 101 tests 通过，lint 0 errors”，与代码层面读取一致，无回退。

### 2.3 后端测试 instanceof 编译错误 —— gap（blocker）

文件：  
- `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/MessageTest.java:25`  
- `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/CommentTest.java:25`

现有代码：
```java
// 不应是 DomainException，避免被 GlobalExceptionHandler 映射为 400
assertFalse(ex instanceof DomainException);
```

**根因**：`MessageNotFoundException`/`CommentNotFoundException` 继承 `NotFoundException`（→`RuntimeException`，实现 `DomainExceptionContract`），**不继承** `DomainException`。Java 语言规范要求 `instanceof` 左右两类型必须有继承关系，两者无继承关系 ⇒ 编译失败，后端测试模块无法编译。

**注释意图**："不应是 DomainException（避免被 GlobalExceptionHandler 映射为 400）"，业务语义合理，资源不应返回 400 而应返回 404（符合 M-02），但 `instanceof` 写法在 Java 里不通过编译。

---

## 3. 意见清单

### 意见 #1（blocker）：后端测试代码编译错误

- **位置**：`MessageTest.java:25`、`CommentTest.java:25`
- **级别**：blocker
- **描述**：`assertFalse(ex instanceof DomainException)` 因左右无继承关系无法编译，导致后端测试模块编译失败，阻断 P3 测试执行。
- **建议修法（方案 A）**：修改测试代码，不再使用跨继承树的 `instanceof DomainException`。两种等价写法任选其一：
  1. **最简**：直接删除第 24-25 行（注释 + `assertFalse(...)`），保留第 22 行 `assertInstanceOf(NotFoundException.class, ex)` 已充分验证异常类型。
  2. **保留语义**：改为 `assertFalse(DomainException.class.isInstance(ex))`——`Class.isInstance()` 是运行时检查，不受编译期继承关系限制，可保留"不是 DomainException"的断言语义。
- **责任方**：backend-dev（测试文件仅评审可测试性，不由本 agent 修改）
- **不推荐方案 B**：让 `NotFoundException` 继承 `DomainException`——这会导致资源不存在被 `GlobalExceptionHandler` 映射为 400，与 M-02（资源不存在返回 404）冲突。

---

## 4. 总结论

**`gap`**

**理由**：  
后端 pom.xml 父坐标修复正确；前端 5 个文件修复合理、无回退；但后端测试代码 `MessageTest.java:25`、`CommentTest.java:25` 仍存在 `instanceof` 编译错误（blocker），未按方案 A 修复。存在未解决问题，P2 不可 pass。

**后续流程**：  
1. backend-dev 按方案 A 修改 `MessageTest.java:25`、`CommentTest.java:25` 两处测试代码。
2. 发起 re-review#5，复查测试文件修复及后端测试编译。
3. re-review#5 pass 后，由本 agent 对评审范围内全部文件（6 个）执行 `git add` + `git commit`（显式路径，中文 conventional，正文首行引用本报告路径），不 push。

**本次未提交任何 commit**（gap 期间提交权冻结）。

---

## 5. 证据锚点

- `backend/domains/message/pom.xml:7`：`<groupId>com.drizzlepal</groupId>`（父坐标修复已生效）
- `frontend/apps/web/components/message-list.tsx:1-254`：TSX 解析无误，逻辑完整
- `frontend/apps/web/src/__tests__/message-api.test.ts:68-70,79-81,147-149,178-186`：serverFetch 断言与端点契约一致
- `frontend/apps/web/src/__tests__/comment-list.test.tsx:80-84,106`：发表清空/删除断言正确
- `frontend/apps/web/src/__tests__/comment-thread.test.tsx:79-83,113-118,140`：发表/回复/删除断言正确
- `frontend/packages/ui/src/components/comment-thread.tsx:227-234,262-264,278-294,430`：清空、回调、弹框渲染修复到位
- `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/MessageTest.java:24-25`：`assertFalse(ex instanceof DomainException)` 编译错误
- `backend/domains/message/domain/src/test/java/com/drizzlepal/domains/message/domain/CommentTest.java:24-25`：同上
