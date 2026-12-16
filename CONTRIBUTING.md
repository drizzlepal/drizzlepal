# 贡献指南

感谢你对 DrizzlePal 的关注！本文档说明如何参与贡献。

---

## 📋 目录

- [行为准则](#行为准则)
- [开发环境准备](#开发环境准备)
- [分支与提交规范](#分支与提交规范)
- [代码风格与检查](#代码风格与检查)
- [测试要求](#测试要求)
- [PR 流程](#pr-流程)
- [子树推送策略](#子树推送策略)
- [常见问题](#常见问题)

---

## 行为准则

请阅读并遵守 [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md)。核心原则：

- 尊重所有贡献者
- 保持建设性、包容性的讨论
- 接受建设性批评
- 关注对社区最有利的方案

---

## 开发环境准备

### 必备工具

| 工具 | 版本要求 | 安装方式 |
|------|----------|----------|
| Docker + Docker Compose | ≥ 29.x | 官方安装包 / `mise install docker` |
| Java (JDK) | 17 (LTS) | `mise install java liberica-17` |
| Node.js | ≥ 20.9 | `mise install node 22` |
| pnpm | 10.4.1 | `mise install pnpm@10.4.1` |
| Python | ≥ 3.14 | `mise install python 3.14` |
| uv | latest | `pip install uv` 或 `mise install uv` |
| mvnd | 1.0.6 | `mise install mvnd@1.0.6` |

### 环境验证

```bash
# 验证 Java 17
java -version  # 应显示 17.x

# 验证 mvnd
mvnd -v

# 验证 Node/pnpm
node -v && pnpm -v

# 验证 Python/uv
python -V && uv --version

# 验证 Docker
docker compose version
```

### IDE 推荐配置

- **IntelliJ IDEA Ultimate** (后端首选)
  - 安装 Lombok、Checkstyle、ArchUnit 插件
  - 导入 `backend/.idea` 或使用 `backend/` 作为模块根目录
- **VS Code** (前端/智能体首选)
  - 安装推荐扩展：`.vscode/extensions.json`
  - 工作区设置：`.vscode/settings.json`

---

## 分支与提交规范

### 分支模型

```
main (受保护，仅允许 PR 合入)
  ├── feature/xxx   # 新功能
  ├── fix/xxx       # Bug 修复
  ├── refactor/xxx  # 重构
  ├── docs/xxx      # 文档更新
  └── chore/xxx     # 构建/工具/依赖更新
```

### 提交信息规范 (Conventional Commits)

```
<type>[optional scope]: <description>

[optional body]

[optional footer(s)]
```

| Type | 说明 |
|------|------|
| `feat` | 新功能 |
| `fix` | Bug 修复 |
| `refactor` | 重构 (非功能性变更) |
| `perf` | 性能优化 |
| `docs` | 文档更新 |
| `test` | 测试相关 |
| `chore` | 构建/工具/依赖更新 |
| `style` | 格式调整 (不影响逻辑) |
| `ci` | CI/CD 配置变更 |

**示例：**
```
feat(flink): 新增 CDC 管道模块支持多端 Sink

- 增加 Doris/ClickHouse/MySQL/Kafka 四种 Sink
- 支持 Schema 演进与维表 Join
- 17 单测覆盖 SchemaEvolutionHandler 与 TableJoinEnrichment

Closes #123
```

---

## 代码风格与检查

### 后端

```bash
# 编译 + Checkstyle + PMD + SpotBugs + JaCoCo
bash scripts/rebuild-backend.sh --skip-tests

# 单模块快速检查
cd backend
mvnd -s settings/settings.xml -pl domains/tag -Pchecks clean compile
```

**关键规则：**
- Checkstyle：120 列、4 空格缩进、中文 Javadoc、无 Lombok、无 hutool (除 `commons.utils`)
- 方法 ≤ 80 行，类命名无冗余后缀
- ArchUnit：领域层禁止依赖 api/application/infrastructure 与技术框架包

### 前端

```bash
# 进入工作区根目录
cd frontend

# 按包执行 (无根级 test/typecheck)
pnpm --filter web lint
pnpm --filter web typecheck
pnpm --filter web test
pnpm --filter web build
```

**CI 阶段顺序（强制）：** `install → lint → typecheck → test → build`

### 基础设施

```bash
# 端口校验
bash infrastructure/docker/scripts/check-ports.sh

# Compose 渲染校验
bash infrastructure/docker/scripts/dev.sh config postgres-18-ha
```

---

## 测试要求

### 后端

| 测试类型 | 运行方式 | 要求 |
|----------|----------|------|
| 单元测试 | `mvnd test` | 每个测试必须使用 `TestIo.input/output`，报告经 `test-report.sh` |
| 集成测试 | `mvnd -Dtest=*IntegrationTest test` | Testcontainers，**串行** (`forkCount=1`)，需 Docker |
| 质量门禁 | `-Pchecks` | Checkstyle + PMD + SpotBugs + JaCoCo (行覆盖 ≥80%、分支 ≥70%) |

### 前端

```bash
pnpm --filter web test        # Vitest 单测
pnpm --filter web e2e         # Playwright E2E (需后端 9005/9000)
```

### 智能体

```bash
cd agentic
uv run pytest -v -m "not integration"  # 单元测试
# 集成测试需 INTEGRATION_API_KEY 或 OPENAI_API_KEY
```

---

## PR 流程

1. **Fork & Clone**
   ```bash
   git clone https://github.com/drizzlepal/drizzlepal.git
   cd drizzlepal
   ```

2. **创建分支**
   ```bash
   git checkout -b feat/your-feature-name
   ```

3. **开发 & 自测**
   - 遵循上述代码风格与测试要求
   - 本地跑通相关测试

4. **提交**
   ```bash
   git add .
   git commit -m "feat(scope): 你的描述"
   ```

5. **推送 & 创建 PR**
   ```bash
   git push origin feat/your-feature-name
   # 在 GitHub 创建 PR，指向 main
   ```

6. **PR 检查清单**
   - [ ] 通过所有 CI 检查 (绿色)
   - [ ] 包含必要的测试
   - [ ] 更新相关文档 (README/CHANGELOG/架构文档)
   - [ ] 提交信息符合 Conventional Commits
   - [ ] 无冲突，可直接合入

7. **Code Review**
   - 至少 1 位维护者 Approve
   - 解决所有 Conversation

8. **合入 & 子树同步**
   - Squash 合并到 main
   - 维护者执行 `scripts/subtree-push.sh` 推送子树

---

## 子树推送策略

每次 `git commit` 后必须执行：

```bash
# 1. 推送主仓库
git push origin main:main

# 2. 检查变更目录
git diff --name-only HEAD~1 HEAD

# 3. 按目录推送子树 (仅有变更的)
# backend/ 变更 →
bash scripts/subtree-push.sh backend

# frontend/ 变更 →
bash scripts/subtree-push.sh frontend

# infrastructure/ 变更 →
bash scripts/subtree-push.sh infrastructure

# 多个目录有变更 → 分别推送
```

> ⚠️ 禁止切换到 `gitea-frontend/main` 等子树上游分支操作，仅在本地 main 操作。

---

## 常见问题

### Q: 后端构建失败 "Could not find artifact..."

**A:** 检查 Nexus 是否可达 (`http://localhost:18081`)，确认 `settings.xml` 镜像配置正确，或尝试 `mvnd -U` 强制更新快照。

### Q: 前端 `pnpm install` 后 dev server 报 `MODULE_NOT_FOUND`

**A:** `pnpm install` 会改变 `node_modules/.pnpm` 哈希路径，**必须重启 dev server** (`bash scripts/start-frontend-web.sh -k && bash scripts/start-frontend-web.sh -d`)。

### Q: Redis 集成测试报 "Connection refused"

**A:** 集成测试需 Docker + Testcontainers，确保 `docker ps` 正常，本地 CI 需配置 `services: docker`。

### Q: Checkstyle 报 "Missing a Javadoc comment"

**A:** 所有 public class/method/field 必须有中文 Javadoc，格式：
```java
/**
 * 简短描述。
 *
 * @param name 参数说明
 * @return 返回值说明
 */
```

### Q: ArchUnit 报 "domain layer depends on infrastructure"

**A:** 领域层类不得直接依赖 `org.apache.ibatis`、`com.baomidou`、`org.hibernate`、`jakarta.persistence` 等技术框架包，改用 Port/Repository 接口。

---

## 联系方式

- **Issues**: [GitHub Issues](https://github.com/drizzlepal/drizzlepal/issues)
- **Discussions**: [GitHub Discussions](https://github.com/drizzlepal/drizzlepal/discussions)
- **Security**: 请发送至 security@drizzlepal.com (见 [SECURITY.md](SECURITY.md))

---

**再次感谢你的贡献！** 🎉