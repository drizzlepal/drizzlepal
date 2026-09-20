# DrizzlePal 架构速查记忆

## 三工程定位

| 工程 | 技术栈 | 核心职责 | 端口范围 |
|------|--------|----------|----------|
| **infrastructure** | Docker Compose | 中间件服务编排 | 10000-39999 |
| **backend** | Java 17 + Spring Boot | 业务逻辑 + API | 9000-9999 |
| **frontend** | Next.js 16 + React | 用户界面 | 3000 |

---

## Backend 模块速查

```
commons/
├── security   → JWT/Token 认证
├── web        → 异常处理/TraceId
├── rpc        → Dubbo 过滤器
├── gateway    → 日志/限流/统计
├── logging    → 异步日志/文件策略
└── test       → 测试基础设施

domains/
├── common     → 共享抽象 (异常基类/DO基类/仓储基类)
├── auth       → RBAC 权限 (用户/角色/权限/组织/资源)
├── tag        → 标签管理 (标签/标签类别)
├── schedule   → 定时任务 (skeleton)
├── content    → 内容管理
└── workflow   → 工作流引擎

bootstrap → 各域独立启动类
gateway   → API 网关 (Spring Cloud Gateway WebFlux)
```

---

## Backend 端口分配

| 服务 | HTTP | Dubbo | Metadata | QOS |
|------|------|-------|----------|-----|
| Gateway | 9000 | - | - | - |
| Auth | 9010 | 9011 | 9012 | 9013 |
| Tag | 9020 | 9021 | 9022 | 9023 |

---

## Frontend 结构速查

```
apps/
├── web        → 主应用 (Next.js App Router)
└── ui-docs    → 组件文档

packages/
├── ui         → 共享 UI 组件 (@workspace/ui)
├── business-ui → 业务组件
├── commons    → 公共逻辑
└── domains    → 域相关逻辑
```

---

## Infrastructure 服务速查

| 服务 | 端口 | 用途 |
|------|------|------|
| PostgreSQL 18 | 15432 | 主数据库 |
| Redis 7.2 Cluster | 17379-17384 | 缓存/会话 |
| Nacos 3.1 | 18840-18842 | 服务发现/配置 |
| Elasticsearch 8.15 | 19200-19202 | 搜索引擎 |
| MinIO | 19000-19005 | 对象存储 |
| Nexus3 | 18081 | Maven 私服 |

---

## 关键命令速查

```bash
# 启动全部基础设施
cd infrastructure && bash docker/scripts/dev.sh up-all

# 构建后端 (Java 17)
JAVA_HOME=/home/songyu/data/mise/installs/java/liberica-17.0.16+12 \
/home/songyu/data/mise/installs/mvnd/1.0.6/maven-mvnd-1.0.6-linux-amd64/bin/mvnd \
  -e -s settings/settings.xml -f pom.xml '-Dmaven.test.skip=true' clean compile

# 启动前端
cd frontend && pnpm install && pnpm dev
```

---

## 架构核心规则

1. **六边形架构**: api → infrastructure → application → domain (由外向内依赖)
2. **域隔离**: 每个业务域独立数据库 schema、独立部署
3. **域间通信**: Dubbo RPC (auth/tag/content)
4. **统一入口**: Gateway 路由转发
5. **配置集中**: Nacos + 环境变量

---

*速查记忆 - 2026-09-15*
