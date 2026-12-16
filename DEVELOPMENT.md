# 开发指南

本文档详述 DrizzlePal 本地开发、调试、构建、测试的完整流程，补充 [README.md](README.md) 与 [CONTRIBUTING.md](CONTRIBUTING.md)。

---

## 目录

- [环境初始化](#环境初始化)
- [基础设施管理](#基础设施管理)
- [后端开发](#后端开发)
- [前端开发](#前端开发)
- [智能体开发](#智能体开发)
- [常用脚本速查](#常用脚本速查)
- [常见坑与解决](#常见坑与解决)

---

## 环境初始化

### 一键安装 (mise)

```bash
# 安装 mise (若未安装)
curl https://mise.run | sh

# 激活 mise (按你的 shell)
echo 'eval "$(mise activate bash)"' >> ~/.bashrc  # bash
echo 'eval "$(mise activate zsh)"' >> ~/.zshrc   # zsh
source ~/.bashrc

# 安装项目所需工具 (读取 .mise.toml / .tool-versions)
mise install
```

### 验证

```bash
mise list
# 应显示：
# java liberica-17.0.16+12
# node 22.21.1
# pnpm 10.4.1
# python 3.14.x
# mvnd 1.0.6
# uv 0.x.x
```

---

## 基础设施管理

### 两套脚本体系

| 脚本 | 定位 | 典型用法 |
|------|------|----------|
| `scripts/infra.sh` | **守卫式、Agent 安全**通道 | CI、自动化、只读操作 |
| `infrastructure/docker/scripts/dev.sh` | **开发者循环** | 本地日常启停、渲染校验 |

### 常用命令

```bash
# 查看所有可用服务
bash scripts/infra.sh ps
bash infrastructure/docker/scripts/dev.sh   # 交互模式

# 启动全部依赖 (PG/Redis/Nacos/Kafka/MinIO/ES/ZooKeeper/Flink/DS)
bash infrastructure/docker/scripts/dev.sh up-all

# 单服务启停 (服务名 = developments/ 下 yml 基名)
bash infrastructure/docker/scripts/dev.sh up postgres-18-ha
bash infrastructure/docker/scripts/dev.sh down redis-7.2-cluster
bash infrastructure/docker/scripts/dev.sh ps kafka-cluster
bash infrastructure/docker/scripts/dev.sh config postgres-18-ha  # 渲染校验

# 守卫式启动 (CI/自动化)
bash scripts/infra.sh compose-up nacos-without-auth

# Redis 集群初始化 (首次启动后执行一次)
bash infrastructure/docker/scripts/redis-cluster-init.sh 7.2

# 健康检查
bash infrastructure/docker/scripts/infra-up.sh health
```

### 端口规划

| 服务 | 端口范围 | 配置位置 |
|------|----------|----------|
| 后端微服务 | 9000-9999 | `backend/.env` |
| 基础设施 | 10000-39999 | `infrastructure/docker/developments/.env` |
| 前端 | 13000-13011 | 同上 |
| Flink | 18086/18087 | 同上 |
| DolphinScheduler | 12345/12346/15461 | 同上 |

> 端口集中在 `.env`，`check-ports.sh` 校验唯一性。

### 模板渲染

`dev.sh up` 会自动渲染以下 `.tpl` → 实际配置 (Compose 不展开挂载文件内 `${VAR}`)：

- `postgres/18-ha/haproxy.cfg.tpl`
- `postgres/18-ha/keepalived.conf.tpl`
- `mysql/8.0-mgr/proxysql.cnf.tpl`
- `nexus3/nexus.properties.tpl`

并导出运行时环境变量：
- `MINIO_HOST_IP` (当前默认路由 IP)
- `KEEPALIVED_IFACE` (默认路由网卡)
- `POSTGRES18_HA_VIRTUAL_IP` (当前网段 `.200`)

> WSL 换网段后需重新 `dev.sh up` 刷新这些值。

---

## 后端开发

### 目录结构

```
backend/
├── pom.xml                    # 父 POM (revision=1.5.52)
├── settings/
│   ├── settings.xml           # Maven 镜像/认证/本地仓库
│   ├── checkstyle.xml         # Checkstyle 规则
│   └── import-control.xml     # ImportControl 白名单
├── commons/                   # 共享内核
│   ├── utils/                 # 允许 hutool
│   ├── test/                  # TestIoExtension 自动注册
│   ├── security/              # @RequirePermission + AOP
│   ├── web/                   # 全局异常、ErrorCode
│   └── ...
├── domains/                   # 业务域 (六边形架构)
│   ├── auth/                  # 认证授权
│   ├── tag/                   # 标签
│   ├── content/               # 内容
│   ├── schedule/              # 日程
│   ├── workflow/              # 工作流
│   ├── message/               # 消息评论
│   ├── risk/                  # 风控
│   ├── audit/                 # 审计
│   ├── medgo_staffing/        # 医疗排班-人员
│   ├── medgo_shift/           # 医疗排班-班次
│   ├── medgo_registration/    # 医疗挂号
│   ├── port/                  # 端口
│   ├── tool/                  # 工具箱
│   ├── resume/                # 简历
│   ├── common/                # 公共域
│   ├── combined/              # 聚合域
│   ├── message/               # 消息聚合
│   ├── risk/                  # 风控聚合
│   ├── port/                  # 端口聚合
│   └── ...
├── bootstrap/                 # 单体启动入口 (9005)
├── gateway/                   # API 网关 (9000)
├── cdc-sync/                  # CDC 同步
└── flink/                     # Flink 实时计算 (新增)
    ├── flink-cdc/             # CDC 管道
    ├── flink-risk/            # 风控引擎
    └── flink-audit/           # 审计分析
```

### 构建命令

```bash
# 全量构建 (清理、编译、打包、安装到本地仓库)
bash scripts/rebuild-backend.sh

# 跳过测试 (加快验证)
bash scripts/rebuild-backend.sh --skip-tests

# 仅构建指定模块 (含上游依赖 -am)
bash scripts/rebuild-backend.sh domains/tag
bash scripts/rebuild-backend.sh flink-cdc flink-risk flink-audit

# 列出可用目标名
bash scripts/rebuild-backend.sh --list

# 单模块单元测试
cd backend
mvnd -s settings/settings.xml -f domains/tag/application/pom.xml clean test

# 集成测试 (Testcontainers，串行)
mvnd -s settings/settings.xml -f domains/auth/infrastructure/pom.xml \
  -Dtest=AuthQueryRepositoryImplIntegrationTest -DfailIfNoTests=false clean test

# 质量门禁 (Checkstyle+PMD+SpotBugs+JaCoCo)
mvnd -s settings/settings.xml -f domains/tag/pom.xml -Pchecks clean install
```

### 格式化

```bash
# Spotless 格式化 (Checkstyle 规则)
bash scripts/rebuild-backend.sh  # 内含 format
# 或单独
mvnd -s settings/settings.xml -f pom.xml -Pformat
```

### 单体启动 (本地开发默认)

```bash
# 后台启动 (加载 backend/.env，SPRING_PROFILES_ACTIVE=monolith)
bash scripts/start-bootstrap.sh -d

# 查看日志
tail -f nohup-bootstrap.out

# 停止
bash scripts/start-bootstrap.sh -k

# 手动启动 (调试用)
cd backend
mvnd -s settings/settings.xml -f bootstrap/pom.xml \
  -Dspring.profiles.active=monolith spring-boot:run
```

### 关键约定

| 约定 | 说明 |
|------|------|
| **构建工具** | 必须用 `mvnd` (非 `mvn`)，带 `-s settings/settings.xml` |
| **JDK** | 固定 Java 17 (mise 管理的 liberica-17) |
| **领域层禁依赖** | 不得直接依赖 api/application/infrastructure、ibatis/mybatis/hibernate/jpa 等技术框架包 |
| **Checkstyle** | 120 列、4 空格、中文 Javadoc、方法 ≤80 行、无 Lombok、无 hutool (除 `commons.utils`) |
| **ImportControl** | `backend/settings/import-control.xml` 白名单管理，跨域通过 Port 接口 |
| **测试** | 必须使用 `TestIo.input/output`，报告经 `backend/scripts/test-report.sh` |
| **集成测试** | Testcontainers，**串行** (`forkCount=1`)，需 Docker |
| **跨域 Dubbo** | Consumer 定义 Port 接口 + `XxxPortImpl` (`@Resource ApiService`)；Provider 暴露 `XxxApiServiceImpl` (`@Component @DubboService`) |

### 微服务模式

```bash
# 环境变量
SPRING_PROFILES_ACTIVE=microservice
# 加载 Nacos application-microservice.yml
# 自动注册 Dubbo ReferenceBean (bootstrap 中无)
```

---

## 前端开发

### 目录结构

```
frontend/
├── package.json              # pnpm workspace + Turborepo
├── turbo.json                # Pipeline 定义
├── apps/
│   ├── web/                  # Next.js 16 管理端 (端口 3000/10003)
│   ├── ui-docs/              # 组件文档站 (端口 3001)
│   └── med-go/               # Taro + React 小程序
└── packages/
    ├── ui/                   # Radix + Tailwind v4 组件库
    ├── taro-ui/              # 小程序组件
    ├── business-ui/          # 业务组件
    ├── commons/              # 工具函数、错误处理 (TOKEN_INVALID_MESSAGE, isAuthError)
    ├── domains/*             # 业务域共享
    ├── eslint-config/        # 共享 ESLint 配置
    └── typescript-config/    # 共享 TS 配置
```

### 常用命令

```bash
cd frontend

# 安装依赖
pnpm install

# 开发服务器
pnpm --filter web dev          # 端口 3000 (生产预览)
pnpm --filter web dev:test     # 端口 10003 (开发调试，推荐)

# 构建/检查 (CI 顺序强制：install → lint → typecheck → test → build)
pnpm --filter web lint
pnpm --filter web typecheck    # tsc --noEmit
pnpm --filter web test         # Vitest
pnpm --filter web build        # Next.js build

# UI 包 (无需 build，Vitest aliases @workspace/* → packages/*/src)
pnpm --filter ui test

# 小程序
pnpm --filter med-go dev:weapp
```

### 认证错误处理

```typescript
// packages/commons/src/errors/index.ts
import { isAuthError, TOKEN_INVALID_MESSAGE } from '@/errors';

// 在 Server Action 错误捕获中
if (isAuthError(err)) {
  // 提示"登录已过期，请重新登录"
  router.push("/login?reason=expired");
}
```

### 常见坑

| 现象 | 原因 | 解决 |
|------|------|------|
| `pnpm install` 后 dev 报 `MODULE_NOT_FOUND` | `.pnpm` 哈希路径变更 | **重启 dev server** (`bash scripts/start-frontend-web.sh -k && bash scripts/start-frontend-web.sh -d`) |
| 端口 3000 无热更 | 可能是 standalone preview server (`next start`) | 用 `dev:test` (10003) 或重新 `next build` |
| Hydration mismatch 全是 `--darkreader-inline-*` | Dark Reader 扩展修改 DOM | 保留 `<meta name="darkreader-lock" />` 在 `app/layout.tsx` |
| Theme 闪烁 | SSR 与客户端不一致 | `theme-init` 内联脚本 + `drizzlepal_theme` cookie + `getThemeCookieOverride` |

---

## 智能体开发

### 目录结构

```
agentic/
├── pyproject.toml            # uv 项目配置
├── uv.lock                   # 锁文件
├── pytest.ini                # pytest 配置
├── src/
│   └── agentic/              # 主包
│       ├── __main__.py       # 入口 (agentic = "agentic:main")
│       ├── tools/            # 工具定义
│       └── ...
└── tests/
    ├── unit/                 # 单元测试
    └── integration/          # 集成测试 (需 API Key)
```

### 常用命令

```bash
cd agentic

# 同步依赖
uv sync --dev

# 单元测试
uv run pytest -v -m "not integration"

# 集成测试 (需 INTEGRATION_API_KEY 或 OPENAI_API_KEY)
export INTEGRATION_API_KEY=xxx
uv run pytest -v -m integration

# 运行入口
uv run agentic
```

---

## 常用脚本速查

| 脚本 | 用途 | 典型参数 |
|------|------|----------|
| `scripts/infra.sh` | 守卫式基础设施操作 | `ps` `status <c>` `logs <c> [n]` `restart\|start\|stop <c…>` `exec <c> <cmd…>` `compose-up <file.yml…>` |
| `scripts/rebuild-backend.sh` | 后端全量/增量构建 | `--skip-tests` `--list` `domains/tag` `flink-cdc` |
| `scripts/start-bootstrap.sh` | 单体后端启停 | `-d` 后台 `-k` 停止 |
| `scripts/start-frontend-web.sh` | 前端 Web 启停 | `-d` 后台 `-k` 停止 |
| `scripts/subtree-push.sh` | 推送子树到 Gitea | `all\|backend\|frontend\|infrastructure` `[-f]` |
| `scripts/jenkins-trigger.sh` | 触发 Jenkins 流水线 | `<job-name> [参数...]` |
| `scripts/jenkins-poll.sh` | 轮询 Jenkins 结果 | `<job-name> <build-number>` |

---

## 常见坑与解决

### 后端

| 问题 | 原因 | 解决 |
|------|------|------|
| `Could not find artifact` | Nexus 不可达/镜像配置错 | 检查 `settings.xml`、`http://localhost:18081` 可达性 |
| `ensureResourceGranted` 报错 | 旧手写校验残留 | 搜索全局替换为 `@RequirePermission` |
| Checkstyle 报 `Missing a Javadoc` | 缺中文 Javadoc | 补全类/方法/字段 Javadoc |
| ArchUnit 报 `depends on infrastructure` | 领域层直接用技术框架包 | 改用 Port/Repository 接口 |
| 集成测试 `Connection refused` | 无 Docker/Testcontainers | 确保 Docker 运行、CI 配置 `services: docker` |
| `mvnd` 报 `JAVA_HOME not Java 17` | 环境变量指向 JDK 21 | `export JAVA_HOME=/path/to/java17` 或依赖 mise 自动检测 |

### 前端

| 问题 | 原因 | 解决 |
|------|------|------|
| `pnpm install` 后 dev 报 `MODULE_NOT_FOUND` | `.pnpm` 哈希路径变更 | **重启 dev server** (`bash scripts/start-frontend-web.sh -k && bash scripts/start-frontend-web.sh -d`) |
| 端口 3000 无热更 | standalone preview server | 用 `dev:test` (10003) 或重新 `next build` |
| Hydration mismatch `--darkreader-inline-*` | Dark Reader 扩展 | 保留 `<meta name="darkreader-lock" />` |
| Theme 闪烁 | SSR/客户端不一致 | `theme-init` 内联脚本 + cookie 同步 |

### 基础设施

| 问题 | 原因 | 解决 |
|------|------|------|
| `check-ports.sh` 报冲突 | `.env` 端口重复/超范围 | 调整 `.env` 端口、豁免列表 (`KAFKA_UI_PORT` 等) |
| Nacos 健康检查 404 | v1 console 端点下线 | 已修正为 `/v1/ns/operator/metrics` |
| Redis `redis-cli` 不存在 | 宿主机未装 | 已修正回退容器内执行 |
| WSL 换网段后 MinIO/Keepalived 失效 | 环境变量缓存旧 IP | 重新 `dev.sh up` 刷新运行时环境变量 |

---

## 调试技巧

### 后端远程调试

```bash
# 在 start-bootstrap.sh 或 mvnd spring-boot:run 中添加
# -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
# IDE 连接 localhost:5005
```

### 前端调试

```bash
# VS Code launch.json
{
  "type": "node",
  "request": "launch",
  "name": "Next.js Debug",
  "runtimeExecutable": "pnpm",
  "runtimeArgs": ["--filter", "web", "dev:test"],
  "cwd": "${workspaceFolder}/frontend"
}
```

### 基础设施日志

```bash
# 查看特定服务日志
bash infrastructure/docker/scripts/dev.sh logs postgres-18-ha

# 守卫式查看
bash scripts/infra.sh logs postgres-18-ha 100
```

---

## 版本发布

### 版本号规则

- 单一事实来源：
  - 后端：`backend/pom.xml` `<revision>`
  - 前端：`apps/<app>/package.json` `version`
  - 根 `package.json` 仅作参考
- 发布标签：`<svc>-v<version>` (如 `gateway-v1.5.52`)

### 发布流程

1. `git commit` 所有变更
2. `scripts/subtree-push.sh all` 推送子树
3. Jenkins `backend-release-<svc>` / `frontend-release-<app>` 自动构建镜像、推送 Nexus、打标签
4. 部署流水线 `deploy-backend-<svc>` / `deploy-frontend-<app>` 滚动更新

---

**更多细节请参考：**
- [README.md](README.md) - 项目总览
- [CONTRIBUTING.md](CONTRIBUTING.md) - 贡献流程
- [AGENTS.md](AGENTS.md) - Agent 协作规范
- [backend/README.md](backend/README.md) - 后端架构与约定
- [frontend/README.md](frontend/README.md) - 前端架构与数据流
- [infrastructure/README.md](infrastructure/README.md) - 基础设施运维
- [docs/flink-architecture.md](docs/flink-architecture.md) - Flink 架构设计
- [docs/flink-dolphinscheduler-integration.md](docs/flink-dolphinscheduler-integration.md) - DS 集成指南