# DrizzlePal 项目架构分析

## 项目概述

DrizzlePal 是一个基于**微服务架构**的全栈应用，包含三个独立的工程仓库，通过 VSCode Multi-root Workspace 统一管理。

---

## 工程职责

### 1. infrastructure（基础设施层）
**位置**: `/infrastructure/`
**职责**: 本地开发环境编排与运维

| 功能 | 说明 |
|------|------|
| 环境编排 | Docker Compose 管理所有中间件服务 |
| 服务管理 | Redis、PostgreSQL、MySQL、Elasticsearch、Nacos、Kafka、MinIO 等 |
| 端口管理 | 统一 10000-39999 端口区间，集中配置在 `.env` |
| 开发工具 | Nexus3 (Maven私服)、Jenkins (CI/CD)、SonarQube (代码质量)、Gitea (代码托管) |

**核心约定**:
- 所有服务使用 `network_mode: host`（主机网络）
- 端口、密码集中管理在 `docker/developments/.env`
- `dev.sh` 脚本统一管理服务启停

---

### 2. backend（后端服务层）
**位置**: `/backend/`
**职责**: 业务逻辑实现与 API 服务

**技术栈**:
- Java 17 + Spring Boot 3.5.16
- Spring Cloud 2025.0.3 + Spring Cloud Alibaba 2025.0.0.0
- MyBatis-Plus 3.5.13 + PostgreSQL
- Nacos (服务发现/配置) + Dubbo 3.3.6 (RPC)
- Gateway (Spring Cloud Gateway WebFlux)

**模块结构** (六边形架构):
```
backend/
├── commons/              # 公共能力模块
│   ├── utils/            # 工具类 (hutool shaded)
│   ├── security/         # 安全能力 (JWT/Token)
│   ├── web/              # Web 基础 (异常处理/TraceId)
│   ├── rpc/              # RPC 基础 (Dubbo 过滤器)
│   ├── gateway/          # 网关横切 (日志/限流/统计)
│   ├── logging/          # 日志体系 (异步/文件策略)
│   └── test/             # 测试基础设施
├── domains/              # 业务域模块
│   ├── common/           # 共享通用域抽象
│   │   ├── domain/       # 领域层 (异常基类/值对象)
│   │   └── infrastructure/ # 通用基础设施 (DO基类/仓储基类)
│   ├── auth/             # 认证授权域 (RBAC权限模型)
│   ├── tag/              # 标签管理域
│   ├── schedule/         # 定时任务域 (skeleton)
│   ├── content/          # 内容管理域
│   └── workflow/         # 工作流引擎域
├── bootstrap/            # 启动模块 (各域独立启动)
└── gateway/              # API 网关服务 (端口 9000)
```

**服务端口分配** (9000-9999):
| 服务 | HTTP | Dubbo | Metadata | QOS |
|------|------|-------|----------|-----|
| Gateway | 9000 | - | - | - |
| Auth | 9010 | 9011 | 9012 | 9013 |
| Tag | 9020 | 9021 | 9022 | 9023 |
| Schedule | 9030 | 9031 | 9032 | 9033 |
| Content | 9040 | 9041 | 9042 | 9043 |

**架构特点**:
- 每个业务域独立部署，独立数据库 schema
- 域间通过 Dubbo RPC 通信
- 统一通过 Gateway 路由对外暴露
- 使用 Liquibase 管理数据库迁移

---

### 3. frontend（前端展示层）
**位置**: `/frontend/`
**职责**: 用户界面与交互

**技术栈**:
- Next.js 16 (App Router) + React
- TypeScript 5.9.3
- Tailwind CSS v4 + Radix UI
- pnpm workspaces + Turborepo

**模块结构** (Monorepo):
```
frontend/
├── apps/
│   ├── web/              # 主应用 (Next.js 16)
│   └── ui-docs/          # 组件文档应用
└── packages/
    ├── ui/               # 共享 UI 组件库
    ├── business-ui/      # 业务组件
    ├── commons/          # 公共逻辑
    ├── domains/          # 域相关逻辑
    ├── eslint-config/    # ESLint 配置
    └── typescript-config/ # TS 配置
```

**架构特点**:
- 共享 UI 组件库 (`@workspace/ui`)
- 业务组件与通用 UI 组件分离
- 客户端 API 调用统一走 Axios 封装

---

## 工程关系图

```
┌─────────────────────────────────────────────────────────────────┐
│                        用户浏览器                                │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    frontend (Next.js)                           │
│  • 用户界面渲染                                                   │
│  • 路由管理                                                       │
│  • 状态管理                                                       │
│  • API 请求发起                                                   │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ HTTP/HTTPS
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                  backend/gateway (端口 9000)                     │
│  • 统一 API 入口                                                  │
│  • 路由转发 (/api/auth/** → auth, /api/admin/tags/** → tag)      │
│  • 横切关注点 (日志/限流/统计)                                     │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ Nacos 服务发现
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    backend/domains/*                            │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐       │
│  │   auth   │  │   tag    │  │ schedule │  │ content  │       │
│  │ (RBAC)   │◄─┤ (标签)   │  │ (定时)   │  │ (内容)   │       │
│  └──────────┘  └──────────┘  └──────────┘  └──────────┘       │
│       │              │             │             │              │
│       │              │ Dubbo RPC   │             │              │
│       └──────────────┴─────────────┴─────────────┘              │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ JDBC/RPC
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│               infrastructure (Docker Services)                  │
│  ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐ │
│  │PostgreSQL│ │ Redis   │ │ Nacos   │ │  ES     │ │ MinIO   │ │
│  │ (15432)  │ │(17379)  │ │(18840)  │ │(19200)  │ │(19000)  │ │
│  └─────────┘ └─────────┘ └─────────┘ └─────────┘ └─────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

---

## 数据流

1. **用户请求流**:
   - 浏览器 → frontend (Next.js) → backend/gateway → backend/domains/* → infrastructure (DB/Cache)

2. **域间通信流**:
   - auth ↔ tag (Dubbo RPC): 标签权限校验
   - auth ↔ content (Dubbo RPC): 内容权限校验
   - 所有域 → Nacos: 服务注册/发现

3. **构建部署流**:
   - frontend: `pnpm build` → 静态资源/Next.js standalone
   - backend: `mvnd clean package` → Spring Boot Fat JAR → Docker
   - infrastructure: `docker compose up` → 本地开发环境

---

## 开发约定

### 环境配置
- **端口区间**: infrastructure 10000-39999, backend 9000-9999
- **配置中心**: Nacos (namespace/group 环境变量驱动)
- **服务发现**: Nacos Discovery + Dubbo Registry

### 构建命令
```bash
# infrastructure
cd infrastructure && bash docker/scripts/dev.sh up-all

# backend (Java 17)
JAVA_HOME=.../liberica-17.0.16+12 mvnd -s settings/settings.xml clean compile

# frontend
pnpm install && pnpm dev
```

### 测试策略
- backend: JUnit 5 + Testcontainers (PostgreSQL/Redis)
- frontend: Vitest (单元) + Playwright (E2E)

---

## 关键依赖关系

| 下游 | 上游 | 依赖方式 |
|------|------|----------|
| frontend | backend | HTTP API (通过 Gateway) |
| backend/gateway | backend/domains/* | HTTP (路由转发) |
| backend/domains/* | backend/domains/common | Maven 模块依赖 |
| backend/domains/* | infrastructure | JDBC/Redis/Nacos |
| backend/domains/* ↔ backend/domains/* | Dubbo RPC | 域间调用 |

---

*生成时间: 2026-09-15*
*分析基于: backend/AGENTS.md, frontend/AGENTS.md, infrastructure/AGENTS.md*
