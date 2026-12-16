# DrizzlePal 变更日志

> 遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/) 格式，版本号遵循 [Semantic Versioning](https://semver.org/lang/zh-CN/)。

## [1.5.52] - 2026-12-16

### 新增
- **Flink 实时计算平台三大模块**
  - `flink-cdc`: PostgreSQL CDC 管道 (pgoutput) + Schema 演进 + 维表 Join + 多端 Sink (MySQL/Doris/ClickHouse/Kafka) —— 17 单测通过
  - `flink-risk`: CEP 复杂事件处理 + 多维画像状态后端 (RocksDB TTL) + 实时特征工程 + 规则评分 —— 20 单测通过
  - `flink-audit`: 多源审计流实时聚合 + CEP 异常检测 + 多端 Sink + 告警去重 —— 26 单测通过
- **DolphinScheduler 3.2.0 单机基础设施** (`infrastructure/docker/developments/dolphinscheduler.yml`)
  - Master/Worker/API/Alert/PostgreSQL 单机部署，端口 12345/12346/15461
  - `docs/flink-dolphinscheduler-workflows.json`: 4 个示例工作流 (CDC/风控/审计健康检查 + CDC 补录)
- **Flink Session 集群基础设施** (`infrastructure/docker/developments/flink-cluster.yml`)
  - JobManager + TaskManager (8 slots) + 可选 SQL Client，端口 18086/18087

### 改进
- **基础设施健康检查修复** (`infrastructure/docker/scripts/infra-up.sh`)
  - Nacos 3.x: 迁移至 `/v1/ns/operator/metrics` (原 v1 console 端点已下线)
  - Redis 7.2: 宿主机无 `redis-cli` 时自动回退容器内执行
  - 新增 DolphinScheduler `/actuator/health` 检查
- **Import Control 扩展** (`backend/settings/import-control.xml`)
  - 新增 `flink` 子包允许列表 (`org.apache.flink`/`org.apache.kafka`/`org.rocksdb`/`org.slf4j`)
- **文档同步** (`infrastructure/README.md`, `docs/flink-architecture.md`)
  - 服务表、架构图、常用命令、端口规划、启动命令全部更新
- **全量后端构建验证通过**
  - 12 个业务域 + bootstrap + gateway + cdc-sync + 3 个 Flink 模块全部编译通过

### 修复
- `WebFiltersDomainServiceTest`: 修正测试注释中遗留的 `ensureResourceGranted` 引用为 `@RequirePermission`
- `AuditAnalyticsConfig`: 22 个内部类全部补充中文 Javadoc、修正缩进、HashMap<> 语法、移除重复构造函数
- `AuditFeatureEngineeringTest`: 修正滑动窗口预期值
- 移除 `MySqlMetricsSink.java` 未使用的 import

---

## [1.5.51] - 2026-12-14

### 新增
- **全域权限注解化重构** (`@RequirePermission` + AOP)
  - 覆盖所有 `*InfraController` / `*InfraApi` / `*ApiServiceFacadeInfraApi` 入口点
  - 删除所有 `ensureResourceGranted()` 手写校验
  - 12 个域各提供 `PermissionDelegate` → `AuthRpcApi` 委托模式
  - 单体/微服务双模式均就绪
- **ErrorCode / ErrorType 统一** (`backend/commons/web/.../exception/`)
  - 集中化错误码枚举，`GlobalExceptionHandler` 完全委托化
- **AuthRpcApi 委托模式**
  - 12 个域均有 `*DubboInfraConfig` 注册 `AuthRpcApi`
  - 微服务模式下 `authApiService` ReferenceBean 自动注入

### 改进
- Checkstyle / PMD / SpotBugs / JaCoCo / ArchUnit 规则零修改（仅通过代码调整通过）
- `subtree-push.sh` 增强：仅推送有变更的子树，避免无效推送

### 修复
- Redis 7.2 集群初始化脚本兼容性
- Nacos 3.1 兼容性调整
- 部分领域单元测试补全

---

## [1.5.50] - 2026-11-20

### 新增
- `backend/commons/archunit/` 架构规则强制落地
- `backend/commons/test/` TestIo 自动注册扩展
- `backend/scripts/test-report.sh` 统一测试报告脚本

### 改进
- Maven 依赖版本统一升级
- 前端 CI 阶段顺序强制：install → lint → typecheck → test → build

---

## [1.0.0] - 2026-01-15

### 新增
- 项目初始化：Monorepo 结构确立 (backend/frontend/infrastructure/agentic)
- 后端六边形架构 + 单体/微服务双形态
- 前端 pnpm + Turborepo + Next.js 16
- 基础设施 Docker Compose 编排

---

**完整历史请查看 `git log --oneline --all`**