<div align="center">

# 🐘 DrizzlePal

**一个多语言（Java · TypeScript · Python）的模块化单体 / 微服务双形态平台**

`backend` · `frontend` · `infrastructure` · `agentic` —— 一个仓库，四套技术栈，统一编排。

[![Backend](https://img.shields.io/badge/backend-Java%2017%20%2B%20Spring%20Boot%203.5-2f9e44?logo=openjdk&logoColor=white)](backend/)
[![Frontend](https://img.shields.io/badge/frontend-pnpm%20%2B%20Turborepo%20%2B%20Next.js%2016-000000?logo=nextdotjs&logoColor=white)](frontend/)
[![Infra](https://img.shields.io/badge/infra-Docker%20Compose-2496ED?logo=docker&logoColor=white)](infrastructure/)
[![Agentic](https://img.shields.io/badge/agentic-Python%203.14%20%2B%20uv-3776AB?logo=python&logoColor=white)](agentic/)
[![Version](https://img.shields.io/badge/version-1.5.52-blue)]()
[![Layout](https://img.shields.io/badge/layout-monorepo-informational)]()

</div>

---

## 📖 目录

- [项目简介](#-项目简介)
- [仓库全景](#-仓库全景)
- [系统架构](#-系统架构)
- [技术栈](#-技术栈)
- [快速开始](#-快速开始)
- [子模块文档](#-子模块文档)
- [开发工作流](#-开发工作流)
- [工程约定速查](#-工程约定速查)

---

## 🎯 项目简介

**DrizzlePal** 是一个覆盖「内容管理 / 标签 / 日程 / 工作流 / 消息评论 / 医院挂号 / 风控 / 简历 / 工具箱」等业务的综合平台。仓库采用 **Monorepo + 多技术栈** 组织：

- 后端按 **六边形架构（Hexagonal）** 拆分领域，既能以 **单体（bootstrap）** 一键启动，也能按域拆成 **微服务**（Dubbo + Nacos）。
- 前端是 **pnpm + Turborepo** 工作区，含 Next.js 管理端、Taro 小程序、组件文档站与独立智能体。
- 基础设施用 **Docker Compose** 编排一整套本地依赖（PG/Redis/Nacos/Kafka/MinIO/ES/ZooKeeper…）。
- `agentic` 是独立的 Python 智能体工具链。

> 目标：**一套代码，两种部署形态（单体 / 微服务），本地一键拉起全套依赖。**

---

## 🗂️ 仓库全景

```
drizzlepal/
├── backend/          # Java 17 · Spring Boot 3.5 · Dubbo · Maven 多模块（六边形架构）
├── frontend/         # pnpm + Turborepo · Next.js 16 / Taro / Nuxt
├── infrastructure/   # Docker Compose 本地依赖编排（host 网络，端口 10000-39999）
├── agentic/          # Python 3.14+ · uv · 智能体工具
├── scripts/          # 仓库级运维脚本（infra / rebuild / subtree-push / jenkins…）
├── doc/              # 需求 / 领域建模 / CDC / 简历等文档
├── deploy/           # 前端 standalone 构建产物（gitignore）
└── AGENTS.md         # 全仓库 Agent 协作规范（各栈约定）
```

| 目录 | 技术栈 | 角色 |
|------|--------|------|
| [`backend/`](backend/) | Java 17, Maven, Spring Boot 3.5 | 微服务后端，端口 9000-9999 |
| [`frontend/`](frontend/) | pnpm, Turborepo, Next.js 16 | 前端 monorepo（apps + packages） |
| [`infrastructure/`](infrastructure/) | Docker Compose | 本地开发依赖，端口 10000-39999 |
| [`agentic/`](agentic/) | Python 3.14+, uv, pytest | 智能体工具 |
| [`scripts/`](scripts/) | Bash | 仓库级运维：`infra.sh`、`subtree-push.sh` 等 |

---

## 🏗️ 系统架构

### 逻辑架构（单体形态）

```mermaid
flowchart TB
    subgraph Client["客户端"]
        WEB["Next.js 管理端<br/>apps/web"]
        MINI["Taro 小程序<br/>apps/med-go"]
        DOCS["组件文档站<br/>apps/ui-docs"]
    end

    GW["API 网关<br/>Spring Cloud Gateway · 9000"]

    subgraph Backend["后端领域（六边形：api / application / domain / infrastructure）"]
        AUTH["auth 认证授权"]
        TAG["tag 标签"]
        SCH["schedule 日程"]
        CONTENT["content 内容"]
        WF["workflow 工作流"]
        MSG["message 消息评论"]
        RISK["risk 风控"]
        PORT["port 端口"]
        AUDIT["audit 审计"]
        MEDGO["medgo 挂号<br/>staffing / shift / registration"]
    end

    subgraph Infra["基础设施（Docker Compose）"]
        PG[("PostgreSQL 18")]
        REDIS[("Redis 7.2")]
        NACOS[("Nacos 3.1")]
        MQ[("Kafka / RocketMQ")]
        ZK[("ZooKeeper 3.9")]
        MINIO[("MinIO")]
    end

    WEB --> GW
    MINI --> GW
    DOCS --> GW
    GW --> Backend
    Backend --> PG
    Backend --> REDIS
    Backend --> NACOS
    Backend --> MQ
    Backend --> MINIO
    MQ --> ZK
```

### 部署形态：单体 vs 微服务

```mermaid
flowchart LR
    subgraph Monolith["单体形态（本地开发默认）"]
        B1["bootstrap<br/>DrizzlepalApplication · 9005"] --> DB1[("PG / Redis / Nacos")]
    end

    subgraph Micro["微服务形态（Profile=microservice）"]
        G2["gateway"] --> S1["auth 9010"]
        G2 --> S2["tag 9020"]
        G2 --> S3["content 9040"]
        G2 --> S4["medgo-registration 9090"]
        S1 -. Dubbo .-> S2
        S4 -. Dubbo .-> S5["medgo-shift 9080"]
        S5 -. Dubbo .-> S6["medgo-staffing 9070"]
        S1 & S2 & S3 & S4 & S5 & S6 --> N2[("Nacos 注册/配置")]
    end
```

> 同一套领域代码，通过 `SPRING_PROFILES_ACTIVE` 在 `monolith` / `microservice` 之间切换；跨域调用在单体下是进程内接口，在微服务下自动走 Dubbo。

---

## 🧰 技术栈

| 栈 | 关键组件 |
|----|----------|
| **后端** | Java 17 · Spring Boot 3.5.16 · Spring Cloud 2025 · Dubbo 3.3.6 · MyBatis-Plus 3.5.13 · PostgreSQL 18 · Liquibase · Nacos · Maven（`mvnd`） |
| **前端** | pnpm 10.4.1 · Turborepo · Next.js 16（React 19）· Taro 4（小程序）· Nuxt 3 · Radix + Tailwind v4 · Vitest · Playwright |
| **基础设施** | Docker Compose（host 网络）· PostgreSQL 18 集群/HA · Redis 6.2/7.2 · Nacos 3.1 · Kafka · RocketMQ · MinIO · ES 8.15 · ZooKeeper 3.9 · etcd · Nexus3 · Gitea · Jenkins · SonarQube |
| **智能体** | Python 3.14+ · uv · pytest · httpx · openai · pydantic |

---

## 🚀 快速开始

### 0. 前置条件

| 工具 | 版本 | 说明 |
|------|------|------|
| Docker + Docker Compose | 29.x | 基础设施编排 |
| Java (JDK) | 17 | 后端（`mvnd` 由 mise 管理） |
| Node.js | ≥ 20.9 | 前端（`apps/web` 锁定 22.x） |
| pnpm | 10.4.1 | 前端包管理（mise 管理） |
| Python | ≥ 3.14 | `agentic`（uv 管理） |

### 1. 拉起基础设施

```bash
# 查看可用服务
bash scripts/infra.sh ps

# 启动全部依赖（PG/Redis/Nacos/Kafka/MinIO/ES/ZooKeeper…）
bash infrastructure/docker/scripts/dev.sh up-all

# 或按需启动单个服务
bash infrastructure/docker/scripts/dev.sh up postgres-18-ha
bash infrastructure/docker/scripts/dev.sh up zookeeper-3.9-cluster
```

### 2. 启动后端（单体，端口 9005）

```bash
# 后台启动（自动加载 backend/.env，健康检查 /v3/api-docs/swagger-config）
bash scripts/start-bootstrap.sh -d

# 查看日志 / 停止
tail -f nohup-bootstrap.out
bash scripts/start-bootstrap.sh -k
```

### 3. 启动前端（端口 10003）

```bash
bash scripts/start-frontend-web.sh -d
# 停止：bash scripts/start-frontend-web.sh -k
```

### 4. 打开

- 前端管理端：<http://127.0.0.1:10003>
- 后端接口文档（单体）：<http://127.0.0.1:9005/swagger-ui.html>
- Nacos 控制台：<http://127.0.0.1:18841>

---

## 📚 子模块文档

每个子模块都有独立的 README（含架构说明与入门指南）：

| 子模块 | 文档 | 说明 |
|--------|------|------|
| 后端 | [`backend/README.md`](backend/README.md) | 六边形架构、领域划分、端口、构建测试、Nacos |
| 前端 | [`frontend/README.md`](frontend/README.md) | 应用/共享包、数据流向、CI 阶段 |
| 基础设施 | [`infrastructure/README.md`](infrastructure/README.md) | 服务一览、端口规划、运维脚本 |
| 智能体 | [`agentic/README.md`](agentic/README.md) | Python 工具链、测试 |
| 文档中心 | [`doc/README.md`](doc/README.md) | 需求 / 建模 / CDC 文档索引 |
| 协作规范 | [`AGENTS.md`](AGENTS.md) | 全仓库 Agent 协作与约定 |

---

## 🔁 开发工作流

```mermaid
flowchart LR
    DEV["本地开发"] --> BUILD["构建校验<br/>rebuild-backend.sh"]
    BUILD --> TEST["测试<br/>单测 / Testcontainers"]
    TEST --> COMMIT["git commit"]
    COMMIT --> SUBTREE["subtree-push.sh<br/>按变更目录推送"]
    SUBTREE --> ORIGIN["origin/main"]
    SUBTREE --> GITEA["各子树 gitea-*"]
    COMMIT --> GH["github/main"]
```

常用脚本（`scripts/`）：

| 脚本 | 用途 |
|------|------|
| `infra.sh` | 基础设施守卫式操作（ps/status/logs/restart/exec/compose-up） |
| `rebuild-backend.sh` | 清理、编译、打包并安装后端全部模块到本地 Maven 仓库 |
| `start-bootstrap.sh` | 启动/停止单体后端（`-d` 后台 / `-k` 停止） |
| `start-frontend-web.sh` | 启动/停止前端 Web（端口 10003） |
| `subtree-push.sh` | 推送单仓库与各子树到本地 Gitea |
| `jenkins-trigger.sh` / `jenkins-poll.sh` | 触发 / 轮询 Jenkins 流水线 |

> **子树推送策略**：每次 `git commit` 后，按 `git diff --name-only HEAD~1 HEAD` 判断变更目录（`backend/` `frontend/` `infrastructure/`），只推送有变更的子树，并同步 `git push origin main:main`。

---

## 📐 工程约定速查

- **后端**：用 `mvnd`（非 `mvn`），始终带 `-s settings/settings.xml`，`JAVA_HOME` 固定 Java 17；领域层禁止依赖 api/application/infrastructure 与技术框架；Checkstyle 120 列 / 4 空格 / 中文 Javadoc。
- **前端**：无根 `test`/`typecheck`，按包执行（`pnpm --filter web typecheck`）；CI 顺序 install → lint → typecheck → test → build。
- **基础设施**：端口集中在 `docker/developments/.env`（10000-39999），`check-ports.sh` 校验；`dev.sh` 会预渲染 `.tpl` 模板。
- **提交后**：推送 `origin/main` 与变更子树；禁止切换到子树上游分支。

---

<div align="center">

**DrizzlePal** · 用一套仓库承载全栈与多部署形态

[⬆ 回到顶部](#-目录)

</div>