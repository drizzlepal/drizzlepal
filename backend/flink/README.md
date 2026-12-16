# Drizzlepal Flink 实时计算平台

Flink 1.19 实时计算能力模块，包含三大核心作业，统一由 **DolphinScheduler** 编排调度。

---

## 模块概览

| 模块 | 主类 | 核心能力 | 端口/资源 |
|------|------|----------|-----------|
| `flink-cdc` | `CdcPipelineJob` | PostgreSQL CDC 管道 (pgoutput) + Schema 演进 + 维表 Join + 多端 Sink | JobManager 18086 |
| `flink-risk` | `RiskEngineJob` | CEP 复杂事件处理 + 多维画像状态后端 (RocksDB TTL) + 实时特征工程 + 规则评分 | 同上 |
| `flink-audit` | `AuditAnalyticsJob` | 多源审计流实时聚合 + CEP 异常检测 + 多端 Sink + 告警去重 | 同上 |

---

## 统一运行模式

三个作业均支持以下参数：

```bash
# 通用参数
--config <path>    # 配置文件路径，默认 application.yml
--mode <mode>      # 运行模式：continuous | once | health-check
```

| 模式 | 说明 | 适用场景 |
|------|------|----------|
| `continuous` | 7×24 小时流式运行，DolphinScheduler 守护 | 生产环境持续运行 |
| `once` | 单次批量同步/处理，处理完退出 | 补录、回溯、手动触发 |
| `health-check` | 验证配置+依赖连通性，不启动作业，退出码 0/1 | DolphinScheduler 定时探活 |

> **核心原则**：作业内部**不包含任何调度逻辑**（无 `@Scheduled`、`Timer`、`ScheduledExecutorService`），完全交由 DolphinScheduler 统一编排。

---

## 快速开始

### 1. 环境依赖

```bash
# 启动 Flink Session 集群 (JobManager + TaskManager)
bash infrastructure/docker/scripts/dev.sh up flink-cluster

# 启动 DolphinScheduler (可选，用于编排)
bash infrastructure/docker/scripts/dev.sh up dolphinscheduler

# 启动基础设施 (Kafka/PostgreSQL/Redis/Nacos/MinIO/ES)
bash infrastructure/docker/scripts/dev.sh up-all
```

### 2. 编译打包

```bash
# 编译三个模块 (含测试)
bash scripts/rebuild-backend.sh --skip-tests flink-cdc flink-risk flink-audit

# 仅编译单模块
bash scripts/rebuild-backend.sh --skip-tests flink-cdc
```

### 3. 本地直接运行 (绕过 DolphinScheduler)

```bash
# CDC 管道 - 健康检查
java -jar flink-cdc.jar --config application.yml --mode health-check

# 风控引擎 - 持续运行
java -jar flink-risk.jar --config application.yml --mode continuous

# 审计分析 - 单次批量
java -jar flink-audit.jar --config application.yml --mode once
```

### 4. 向 Flink Session 集群提交

```bash
# 进入 Flink 容器
docker exec -it dev-flink-jobmanager bash

# 提交作业
flink run -c com.drizzlepal.flink.cdc.CdcPipelineJob \
  /opt/flink/jobs/flink-cdc.jar \
  --config /opt/flink/conf/application.yml --mode continuous

flink run -c com.drizzlepal.flink.risk.RiskEngineJob \
  /opt/flink/jobs/flink-risk.jar \
  --config /opt/flink/conf/application.yml --mode continuous

flink run -c com.drizzlepal.flink.audit.AuditAnalyticsJob \
  /opt/flink/jobs/flink-audit.jar \
  --config /opt/flink/conf/application.yml --mode continuous
```

---

## 配置说明

### 统一配置结构

```yaml
flink:
  # 作业级通用配置
  execution:
    checkpointing:
      interval-ms: 60000
      mode: EXACTLY_ONCE
      timeout-ms: 600000
      min-pause-ms: 30000
    parallelism:
      default: 8
      max: 32
    restart-strategy:
      type: exponential-delay
      attempts: 10
      delay-ms: 10000
      max-delay-ms: 600000
    state:
      backend: rocksdb
      rocksdb:
        memory-managed: true
        write-buffer-size: "128MB"

# 各模块特有配置见各模块 README
```

### 配置文件位置

- 开发环境：`src/main/resources/application.yml`
- 生产环境：由 DolphinScheduler 运行时挂载/环境变量注入 (`application-prod.yml`)
- 支持 `${ENV_NAME:default}` 占位符，启动时自动解析环境变量

---

## DolphinScheduler 集成

### 工作流示例

见 `docs/flink-dolphinscheduler-workflows.json`，包含 4 个可导入工作流：

| 工作流 | 调度 | 依赖 | 说明 |
|--------|------|------|------|
| `flink-cdc-pipeline` | 每天 02:00 | - | CDC 健康检查 |
| `flink-risk-engine` | 每 5 分钟 | CDC | 风控健康检查 |
| `flink-audit-analytics` | 每 10 分钟 | CDC + Risk | 审计健康检查 |
| `flink-cdc-backfill` | 手动触发 | - | CDC 补录 (`mode=once`) |

### 导入方式

1. 访问 DolphinScheduler Web UI：`http://127.0.0.1:12346` (admin/dolphinscheduler123)
2. 项目管理 → 导入工作流定义 → 上传 JSON
3. 配置租户、资源队列、告警组
4. 上线运行

---

## 模块详细文档

| 模块 | 文档 |
|------|------|
| `flink-cdc` | [flink-cdc/README.md](flink-cdc/README.md) |
| `flink-risk` | [flink-risk/README.md](flink-risk/README.md) |
| `flink-audit` | [flink-audit/README.md](flink-audit/README.md) |

---

## 架构设计

详见架构设计文档：

- [Flink 架构设计](../docs/flink-architecture.md)
- [DolphinScheduler 集成指南](../docs/flink-dolphinscheduler-integration.md)
- [示例工作流定义](../docs/flink-dolphinscheduler-workflows.json)

---

## 监控与运维

| 入口 | 地址 | 说明 |
|------|------|------|
| Flink Web UI | `http://127.0.0.1:18086` | 作业监控、检查点、反压 |
| Flink REST API | `http://127.0.0.1:18086` | 作业提交、保存点、指标 |
| DolphinScheduler UI | `http://127.0.0.1:12346` | 工作流编排、实例、日志 |
| 告警通道 | 邮件/钉钉/Webhook | 配置于工作流 `warningType` |

---

## 常见问题

| 问题 | 解决 |
|------|------|
| `ClassNotFoundException` 提交作业 | 确认 fat-jar 已正确打包 (`maven-shade-plugin`)，依赖版本与集群 Flink 版本一致 (1.19.1) |
| 检查点失败/超时 | 检查 MinIO/S3 连通性、RocksDB 磁盘空间、网络延迟 |
| 反压严重 | 调大 `parallelism`、优化算子逻辑、检查下游 Sink 吞吐 |
| DolphinScheduler 任务卡住 | 检查 Worker 心跳、资源队列配额、作业日志报错 |
| 配置占位符未解析 | 确认环境变量名与 `${ENV_NAME:default}` 匹配，启动前已注入 |

---

## 版本发布

```bash
# 版本号单一事实来源
backend/pom.xml -> <revision>1.5.52</revision>

# 发布标签
flink-cdc-v1.5.52
flink-risk-v1.5.52
flink-audit-v1.5.52

# 镜像标签
drizzlepal/flink-cdc:1.5.52
drizzlepal/flink-risk:1.5.52
drizzlepal/flink-audit:1.5.52
```

---

## 相关脚本

| 脚本 | 用途 |
|------|------|
| `scripts/rebuild-backend.sh` | 编译打包安装本地仓库 |
| `scripts/subtree-push.sh` | 推送 flink 子树到 Gitea |
| `infrastructure/docker/scripts/dev.sh` | Flink/DS 集群启停 |
| `infrastructure/docker/scripts/infra-up.sh` | 基础设施健康检查 |