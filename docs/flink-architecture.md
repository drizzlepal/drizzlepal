# Drizzlepal Flink 实时计算平台架构设计文档

## 1. 概述

本文档描述 Drizzlepal 基于 Apache Flink 1.19 的实时计算平台架构，包含三大核心能力：

- **Flink CDC**：PostgreSQL 变更捕获 → 多表流式 Join → 多端 Sink（Doris/ClickHouse/MySQL/Kafka）
- **Flink Risk**：CEP 复杂事件处理 + 多维画像状态后端 + 毫秒级风控判定
- **Flink Audit**：多窗口实时聚合 + CEP 异常检测 + 多端告警分发

**统一编排**：所有 Flink 作业通过 **Apache DolphinScheduler** 进行调度、监控、运维管理。

---

## 2. 整体架构

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                        DolphinScheduler (统一编排中心)                       │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐  ┌──────────────────┐  │
│  │ 定时/触发调度 │  │ 作业生命周期  │  │ 监控告警     │  │ 版本回滚/灰度发布  │  │
│  └─────────────┘  └─────────────┘  └─────────────┘  └──────────────────┘  │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
        ┌───────────────────────────┼───────────────────────────┐
        ▼                           ▼                           ▼
┌───────────────┐           ┌───────────────┐           ┌───────────────┐
│ Flink CDC     │           │ Flink Risk    │           │ Flink Audit   │
│ (数据同步管道) │           │ (风控引擎)     │           │ (审计分析)     │
└───────────────┘           └───────────────┘           └───────────────┘
        │                           │                           │
        ▼                           ▼                           ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                          统一基础设施层                                      │
│  Kafka (事件总线)  │  PostgreSQL (源库)  │  MySQL/Doris/ClickHouse (Sink)  │
│  Redis (缓存/状态) │  RocksDB (Flink状态) │  DolphinScheduler (元数据/调度) │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 3. 模块详细设计

### 3.1 Flink CDC (flink-cdc)

#### 3.1.1 核心能力
- **全量+增量一体化**：无锁快照 + 实时 Binlog 捕获
- **Schema 演进**：自动处理 DDL 变更（增删列、类型变更、表重命名）
- **多表流式 Join**：维表关联（用户、组织、标签、科室、医生等）
- **多端 Sink**：Doris/StarRocks (OLAP)、ClickHouse (OLAP)、MySQL (异构同步)、Kafka (事件流转)
- **Exactly-once**：两阶段提交 + Flink 检查点

#### 3.1.2 关键组件
| 组件 | 职责 |
|------|------|
| `PostgresCdcSourceFactory` | 创建 Ververica Flink CDC PostgreSQL Source |
| `SchemaEvolutionHandler` | DDL 同步、类型映射、字段增删兼容 |
| `TableJoinEnrichment` | 维表异步关联（广播状态 + Async I/O + Redis 缓存） |
| `MySqlSinkFactory` | UPSERT 写入 MySQL，支持动态建表 |
| `DorisSinkFactory` | Stream Load 高性能写入，两阶段提交 |
| `ClickHouseSinkFactory` | JDBC 批量写入 ClickHouse |
| `KafkaSinkFactory` | 变更事件流转，Exactly-once |

#### 3.1.3 配置示例
```yaml
flink:
  cdc:
    postgres:
      hostname: postgres-prod
      port: 5432
      database-name: drizzlepal
      slot-name: flink_cdc_slot
      decoding-plugin-name: pgoutput
      scan:
        parallelism: 8
    tables:
      - name: auth.user
      - name: content.content
      - name: medgo_shift.doctor_shift
    sink:
      mysql:
        enabled: true
        jdbc-url: jdbc:mysql://mysql-sync:3306/drizzlepal_sync
      doris:
        enabled: true
        fenodes: doris-fe:8030
      kafka:
        enabled: true
        bootstrap-servers: kafka:9092
```

#### 3.1.4 DolphinScheduler 调度策略
```json
{
  "name": "flink-cdc-pipeline",
  "schedule": "0 2 * * *",  // 每天 02:00 检查作业健康度
  "timeout": 3600,
  "retry": 3,
  "alert": ["email", "webhook"],
  "params": {
    "config": "application-prod.yml",
    "mode": "health-check"
  }
}
```

---

### 3.2 Flink Risk (flink-risk)

#### 3.2.1 核心能力
- **CEP 模式检测**：暴力破解、凭证填充、会话劫持、异地登录、设备指纹变更
- **多维画像状态后端**：用户/设备/IP 画像，RocksDB 状态后端 + TTL
- **实时特征工程**：滑动窗口聚合 (1m/5m/15m/1h/1d)
- **毫秒级判定**：端到端延迟 < 100ms
- **动态规则热加载**：无需重启作业
- **影子模式**：新规则先跑影子流量对比准确率

#### 3.2.2 关键组件
| 组件 | 职责 |
|------|------|
| `RiskEventSource` | Kafka 多源消费 (风控事件/审计日志/登录日志) |
| `EventNormalizer` | 多源事件归一化为统一 `RiskEvent` 模型 |
| `FeatureEngineering` | 多窗口聚合 + 多维画像状态维护 |
| `BruteForceDetector` | CEP 暴力破解检测 |
| `CredentialStuffingDetector` | CEP 凭证填充检测 |
| `SessionHijackDetector` | CEP 会话劫持检测 |
| `RiskScorer` | 规则引擎评分 + 动作决策 |
| `RiskDecisionSink` | 决策下发到 Kafka → 风控服务异步消费 |

#### 3.2.3 状态模型
```java
// 用户画像状态 (Keyed by userId)
UserProfileState {
  loginCount1m, loginFailCount15m, uniqueIps1h,
  uniqueDevices1d, lastLoginTime, lastLoginIp,
  lastLoginDevice, loginSuccessRate1d
}

// 设备画像状态 (Keyed by deviceId)
DeviceProfileState {
  userCount1d, loginCount1h, failCount15m,
  ipCount1h, firstSeen, lastSeen
}

// IP 画像状态 (Keyed by ip)
IpProfileState {
  userCount1d, loginCount1h, failCount15m,
  deviceCount1h, country, city, isp, reputationScore
}
```

#### 3.2.4 CEP 模式定义
```yaml
cep:
  brute-force:
    pattern: "LOGIN_FAIL{5,} within 15 minutes"
    action: LOCK_ACCOUNT
  credential-stuffing:
    pattern: "LOGIN_FAIL{3,} from different IPs within 5 minutes"
    action: REQUIRE_MFA
  session-hijack:
    pattern: "SESSION_CREATE followed by IP_CHANGE within 1 minute"
    action: REQUIRE_MFA
```

#### 3.2.5 DolphinScheduler 调度策略
```json
{
  "name": "flink-risk-engine",
  "schedule": "0 0/5 * * * ?",  // 每 5 分钟健康检查
  "timeout": 300,
  "alert": ["email", "webhook", "dingtalk"],
  "params": {
    "config": "application-prod.yml",
    "mode": "health-check"
  },
  "dependencies": ["flink-cdc-pipeline"]  // 依赖 CDC 数据就绪
}
```

---

### 3.3 Flink Audit (flink-audit)

#### 3.3.1 核心能力
- **多粒度实时聚合**：10s/1m/5m/15m/1h/1d 全覆盖
- **CEP 异常检测**：错误率突增、登录失败突增、异常操作模式、敏感操作异常
- **多端 Sink**：MySQL (实时聚合表)、Kafka (实时仪表盘)、Doris (离线分析)、Webhook/Email (实时告警)
- **告警去重**：基于 (alert_type, resource_id) 滑动窗口去重
- **多租户隔离**：KeyBy tenant_id 物理隔离

#### 3.3.2 关键组件
| 组件 | 职责 |
|------|------|
| `AuditEventSource` | 4 源 Kafka 消费 (操作/认证/运行/风控) |
| `EventNormalizer` | 多源事件归一化路由 |
| `AuditFeatureEngineering` | 多窗口聚合 (QPS/延迟分位数/错误率/唯一用户) |
| `AnomalyDetector` | CEP 异常检测 + 告警生成 |
| `MetricsSink` | MySQL/Kafka/Doris 多端写入 |
| `AlertsSink` | 实时告警 + 去重 + 多渠道通知 |

#### 3.3.3 聚合指标体系
| 类别 | 指标 | 窗口 |
|------|------|------|
| 操作审计 | QPS by module/action, P50/P95/P99 latency, error rate, unique users | 10s/1m/5m/1h |
| 认证审计 | 登录 QPS, 成功率, 失败原因分布, MFA 触发率, 地域分布 | 1m/5m/15m |
| 运行日志 | 日志级别分布, 错误突增检测, 异常 Top N, 服务健康度 | 1m/5m/1h |

#### 3.3.4 CEP 告警规则
```yaml
cep:
  error-spike:
    pattern: "ERROR{10+} within 1 minute"
    threshold: 10
    severity: HIGH
  login-fail-spike:
    pattern: "LOGIN_FAIL{20+} within 5 minutes"
    threshold: 20
    severity: HIGH
  anomalous-operation:
    pattern: "OPERATION{50+} from single user within 1 minute"
    threshold: 50
    severity: MEDIUM
```

#### 3.3.5 DolphinScheduler 调度策略
```json
{
  "name": "flink-audit-analytics",
  "schedule": "0 0/10 * * * ?",  // 每 10 分钟健康检查
  "timeout": 600,
  "alert": ["email", "webhook"],
  "params": {
    "config": "application-prod.yml",
    "mode": "health-check"
  }
}
```

---

## 4. DolphinScheduler 集成方案

### 4.1 为什么用 DolphinScheduler
| 优势 | 说明 |
|------|------|
| **可视化 DAG** | 拖拽式工作流编排，支持分支/合并/子流程 |
| **多租户/多项目** | 团队隔离，资源配额管理 |
| **丰富的任务类型** | Flink/Spark/SQL/Shell/Python/HTTP/SubProcess |
| **高可用** | Master/Worker 多节点，ZooKeeper 协调 |
| **告警体系** | 邮件/钉钉/企业微信/短信/Webhook 多渠道 |
| **版本管理** | 工作流版本控制，一键回滚 |
| **数据补录** | 指定时间范围一键补录历史数据 |

### 4.2 作业部署模式

#### 4.2.1 Flink Application Mode (推荐生产)
```yaml
# DolphinScheduler Flink 任务配置
taskType: FLINK
flinkVersion: "1.19"
deployMode: "application"  # 或 cluster
jobManagerMemory: 2048
taskManagerMemory: 4096
parallelism: 8
slotSharing: true
savepointPath: "s3://flink-savepoints/drizzlepal/"
```

#### 4.2.2 资源隔离
```yaml
# DolphinScheduler 资源队列配置
queueName: "flink-prod"
queueWeight: 50
maxRunningTasks: 10
taskPriority: HIGH
```

### 4.3 监控与告警集成

#### 4.3.1 Flink 指标采集
```yaml
# DolphinScheduler 监控配置
metrics:
  - name: "flink_job_latency"
    promql: "flink_jobmanager_job_latency_seconds{job_name=~'drizzlepal.*'}"
    threshold: "> 100"
    interval: "30s"
  - name: "flink_checkpoint_duration"
    promql: "flink_jobmanager_job_last_checkpoint_duration{job_name=~'drizzlepal.*'}"
    threshold: "> 60000"
  - name: "flink_backpressure_ratio"
    promql: "flink_taskmanager_job_task_backPressureRatio{job_name=~'drizzlepal.*'}"
    threshold: "> 0.8"
```

#### 4.3.2 业务指标告警
| 告警规则 | 条件 | 严重级 | 通知渠道 |
|----------|------|--------|----------|
| Flink 作业异常停止 | Job status != RUNNING | P0 | 电话+短信+钉钉 |
| 检查点失败率 > 10% | 5分钟内失败率 | P1 | 邮件+钉钉 |
| 反压比例 > 80% | 任务反压比例 | P1 | 钉钉+Webhook |
| Kafka 消费延迟 > 10万 | consumer_lag | P2 | 邮件 |

---

## 5. 部署架构

### 5.1 Kubernetes 部署 (推荐)
```yaml
# Flink Kubernetes Operator CRD
apiVersion: flink.apache.org/v1beta1
kind: FlinkDeployment
metadata:
  name: drizzlepal-flink-cdc
  namespace: flink
spec:
  image: drizzlepal/flink-cdc:1.5.52
  flinkVersion: v1_19
  flinkConfiguration:
    taskmanager.memory.process.size: 4g
    parallelism.default: "8"
    execution.checkpointing.interval: "60s"
    state.backend: rocksdb
    state.backend.incremental: "true"
  serviceAccount: flink-service-account
  jobManager:
    resource:
      memory: "2048m"
      cpu: 1
    replicas: 2  # HA
  taskManager:
    resource:
      memory: "4096m"
      cpu: 2
    replicas: 4
  job:
    jarURI: "s3://flink-jars/drizzlepal-flink-cdc-1.5.52.jar"
    entryClass: "com.drizzlepal.flink.cdc.CdcPipelineJob"
    args: ["--config", "application-prod.yml"]
    state: "running"
    savepointTriggerNonce: 0
```

### 5.2 DolphinScheduler 高可用部署
```yaml
# docker-compose 片段
services:
  dolphinscheduler-master:
    image: apache/dolphinscheduler:3.2.1
    environment:
      - DATABASE_HOST=postgres
      - DATABASE_PORT=5432
      - DATABASE_USERNAME=dolphinscheduler
      - DATABASE_PASSWORD=${DS_DB_PASSWORD}
      - ZOOKEEPER_QUORUM=zookeeper:2181
    deploy:
      replicas: 3
      placement:
        constraints: [node.role == manager]

  dolphinscheduler-worker:
    image: apache/dolphinscheduler:3.2.1
    environment:
      - MASTER_HOST=dolphinscheduler-master
      - WORKER_GROUPS=default,flink
    deploy:
      replicas: 6
      resources:
        limits:
          cpus: '4'
          memory: 8G
```

---

## 6. 运维手册

### 6.1 常用操作

#### 6.1.1 作业启停
```bash
# DolphinScheduler CLI 或 UI 操作
# 启动
curl -X POST "http://ds-api:12345/dolphinscheduler/projects/drizzlepal/process-instances" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"processDefinitionCode": 12345, "scheduleTime": "2024-01-01 00:00:00"}'

# 停止
curl -X POST "http://ds-api:12345/dolphinscheduler/process-instances/stop" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{"processInstanceIds": [67890]}'
```

#### 6.1.2 Savepoint 管理
```bash
# 触发 Savepoint
flink savepoint <job-id> s3://flink-savepoints/drizzlepal/ --drain

# 从 Savepoint 恢复
flink run -s s3://flink-savepoints/drizzlepal/savepoint-xxx \
  -d drizzlepal-flink-cdc-1.5.52.jar
```

#### 6.1.3 数据补录
```bash
# DolphinScheduler 补录
# UI: 项目 -> 工作流定义 -> 补录数据
# 选择时间范围: 2024-01-01 00:00 ~ 2024-01-31 23:59
# 并行度: 4
```

### 6.2 故障排查

#### 6.2.1 常见问题
| 现象 | 可能原因 | 排查步骤 |
|------|----------|----------|
| 作业反复重启 | OOM / Checkpoint 超时 / 反压 | 1. 检查 TM 内存 2. 增加 CP 间隔 3. 扩容并行度 |
| 数据延迟高 | 源端 TPS 突增 / Sink 写入慢 / 反压 | 1. 检查 Kafka Lag 2. 优化 Sink 批量 3. 扩容 Sink 并行度 |
| 数据不一致 | CDC 槽位丢失 / Sink 幂等失败 | 1. 重建复制槽 2. 对比源端行数 3. 重跑补录 |

#### 6.2.2 关键日志查询
```bash
# Flink JobManager 日志
kubectl logs -n flink -l component=jobmanager -f

# Flink TaskManager 日志
kubectl logs -n flink -l component=taskmanager -f

# DolphinScheduler Master 日志
kubectl logs -n dolphinscheduler -l component=master -f
```

---

## 7. 性能调优指南

### 7.1 Flink CDC 调优
| 参数 | 推荐值 | 说明 |
|------|--------|------|
| `scan.parallelism` | 4-8 | 源端并行度，不超过 PG 连接数 |
| `snapshot.fetch.size` | 10000 | 全量快照批次大小 |
| `incremental.commit.interval.ms` | 5000 | 增量提交间隔 |
| `sink.batch-size` | 100-1000 | Sink 批量大小，按目标库调整 |

### 7.2 Flink Risk 调优
| 参数 | 推荐值 | 说明 |
|------|--------|------|
| `state.ttl.user-profile` | 24h | 用户画像过期时间 |
| `state.ttl.device-profile` | 7d | 设备画像过期时间 |
| `execution.checkpointing.interval` | 30s | 风控对延迟敏感，CP 间隔短 |
| `parallelism.default` | 8-16 | 按 TPS 规划 |

### 7.3 Flink Audit 调优
| 参数 | 推荐值 | 说明 |
|------|--------|------|
| `windows` | 10s/1m/5m/15m/1h/1d | 多粒度覆盖实时/离线需求 |
| `execution.checkpointing.interval` | 60s | 分析作业容忍度较高 |
| `sink.mysql.batch-size` | 1000 | 聚合表批量写入 |

---

## 8. 版本发布流程

```mermaid
graph LR
    A[开发分支] --> B[MR 代码评审]
    B --> C[CI: 编译/单测/Checkstyle/PMD/SpotBugs/ArchUnit]
    C --> D[镜像构建: docker build -t drizzlepal/flink-xxx:$VERSION]
    D --> E[推送镜像仓库]
    E --> F[预发环境部署: Helm/ArgoCD]
    F --> G[集成测试/影子流量验证]
    G --> H[生产发布: DolphinScheduler 灰度切流]
    H --> I[监控观察 30min]
    I --> J[全量切换/回滚]
```

---

## 9. 附录

### 9.1 关键端口

| 服务 | 生产/k8s | 开发环境（host 网络） | 用途 |
|------|----------|----------------------|------|
| Flink JobManager REST + Web UI | 8081 | 18086 | 作业提交/管理/监控（REST 与 UI 共用端口） |
| Flink JobManager RPC | 6123 | 18087 | TaskManager 注册、作业分发 |
| DolphinScheduler API | 12345 | 12345 | 调度管理 |
| DolphinScheduler UI | 8080 | 8080/12345 | 可视化编排 |
| Kafka | 9092 | 29092-29097 | 事件总线（开发为 3 节点 KRaft） |
| PostgreSQL | 5432 | 15450（HAProxy 读写入口） | CDC 源库 |
| Redis | 6379 | 17379-17384（集群）/ 18079（单机） | 缓存/维表 |
| MinIO（检查点/Savepoint） | 9000 | 19000 | Flink 状态存储 |

> 开发环境下 Flink 集群由 `infrastructure/docker/developments/flink-cluster.yml` 提供（`dev.sh up flink-cluster`），端口集中声明在 `developments/.env` 的 `FLINK_JOBMANAGER_REST_PORT` / `FLINK_JOBMANAGER_RPC_PORT`。

### 9.2 环境变量参考
```bash
# Flink CDC
export POSTGRES_HOST=postgres-prod
export POSTGRES_PASSWORD=${PG_PASSWORD}
export MYSQL_JDBC=jdbc:mysql://mysql-sync:3306/drizzlepal_sync
export DORIS_FENODES=doris-fe:8030
export KAFKA_BOOTSTRAP=kafka:9092

# Flink Risk
export KAFKA_BOOTSTRAP=kafka:9092
export RISK_RULES_CONFIG=/config/risk-rules.yml

# Flink Audit
export KAFKA_BOOTSTRAP=kafka:9092
export ALERT_WEBHOOK_URL=https://alert-webhook.drizzlepal.com
```

---

## 10. 变更记录

| 版本 | 日期 | 变更内容 | 作者 |
|------|------|----------|------|
| 1.0.0 | 2024-12-15 | 初始版本：Flink CDC/Risk/Audit 三大模块架构设计 | AI Assistant |

---

*文档维护：基础设施团队 | 最后更新：2024-12-15*