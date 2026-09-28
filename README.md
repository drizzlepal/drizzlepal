# DrizzlePal

基于微服务架构的全栈应用 monorepo，通过 VSCode Multi-root Workspace 与统一 Gitea 子树管理四部分工程：

| 目录 | 职责 | 技术栈 |
|------|------|--------|
| `backend/` | 业务微服务（认证授权/标签/日程/内容/工作流/医院挂号） | Java 17 · Spring Boot 3.5 · Dubbo 3 · MyBatis-Plus · PostgreSQL |
| `frontend/` | Web 管理端、小程序 | Next.js 16 · React 19 · Tailwind v4 · Taro 4 |
| `infrastructure/` | 本地开发环境编排（中间件/DevOps 工具） | Docker Compose · host 网络 |
| `docs/` | 产品需求资料归档 | — |

## 快速开始

```bash
# 1. 启动本地基础设施（Nacos/Redis/PostgreSQL/Nexus/Jenkins/Gitea 等）
cd infrastructure && bash docker/scripts/dev.sh up-all

# 2. 启动后端（需先配置 backend/.env，参考各域端口与环境变量）
cd backend && mvnd -s settings/settings.xml -f domains/auth/bootstrap/pom.xml spring-boot:run

# 3. 启动前端管理端
cd frontend && pnpm install && pnpm --filter web dev
```

## 文档导航

| 文档 | 内容 |
|------|------|
| [ARCHITECTURE.md](ARCHITECTURE.md) | 架构分析总览 |
| [backend/README.md](backend/README.md) | 后端模块结构、构建与门禁 |
| [backend/AGENTS.md](backend/AGENTS.md) | 后端详细工程规范（构建/测试/持久化/安全模型） |
| [backend/CI-CD-流程说明.md](backend/CI-CD-流程说明.md) | CI/CD 流水线说明 |
| [frontend/README.md](frontend/README.md) | 前端应用与命令 |
| [frontend/AGENTS.md](frontend/AGENTS.md) | 前端工程规范 |
| [infrastructure/AGENTS.md](infrastructure/AGENTS.md) | 基础设施编排规范 |

## 仓库管理

单仓库 `master` 为上游主干；`backend/`、`frontend/`、`infrastructure/` 通过 `scripts/subtree-push.sh` 子树推送至本地 Gitea 独立仓库（gitea-backend / gitea-frontend / gitea-infra）。
