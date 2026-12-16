# Flink CDC 管道模块

**主类**：`com.drizzlepal.flink.cdc.CdcPipelineJob`

PostgreSQL 变更捕获 (pgoutput) → Schema 演进 → 多表流式 Join → 多端 Sink (MySQL/Doris/ClickHouse/Kafka)

---

## 核心能力

| 能力 | 说明 |
|------|------|
| **全量+增量一体化** | 无锁快照 + 实时 Binlog 捕获，基于 PostgreSQL 10+ 原生 pgoutput 插件 |
| **Schema 演进** | 自动处理 DDL 变更（增删列、类型变更、表重命名），类型映射 PG→Flink→Sink |
| **多表流式 Join** | 维表关联（用户、组织、标签、科室、医生等），广播状态 + Async I/O + Redis 缓存 |
| **多端 Sink** | Doris/StarRocks (OLAP)、ClickHouse (OLAP)、MySQL (异构同步)、Kafka (事件流转) |
| **Exactly-once** | 两阶段提交 Sink + Flink 检查点，端到端精确一次语义 |
| **动态表增删** | 配置热加载，无需重启作业 |

---

## 架构流程

```
PostgreSQL (Debezium pgoutput)
         ↓
Flink CDC Source (并行读取，增量快照)
         ↓
Schema Evolution Handler (DDL 同步、类型映射、字段增删兼容)
         ↓
Table Join Enrichment (维表异步关联：广播状态 + Async I/O + Redis 缓存)
         ↓
┌─────────────────────────────────────────────────────────────┐
│ 多端 Sink（可组合）                                            │
├──────────────┬──────────────┬──────────────┬────────────────┤
│ Doris/StarR  │ ClickHouse   │ MySQL        │ Kafka          │
│ (OLAP 分析)  │ (OLAP 分析)  │ (异构同步)   │ (事件流转)     │
└──────────────┴──────────────┴──────────────┴────────────────┘
```

---

## 关键组件

| 组件 | 职责 | 关键技术点 |
|------|------|------------|
| `PostgresCdcSourceFactory` | 创建 Ververica Flink CDC PostgreSQL Source | pgoutput 插件、并行读取、增量快照、StartupOptions(initial/latest) |
| `SchemaEvolutionHandler` | DDL 同步、类型映射、字段增删兼容 | Debezium JSON 解析、类型映射器、Schema 版本管理、广播状态下发 |
| `TableJoinEnrichment` | 维表异步关联 | 广播状态、Async I/O、Redis 缓存、动态维表配置 |
| `MySqlSinkFactory` | UPSERT 写入 MySQL | 动态建表、两阶段提交、批量刷新 |
| `DorisSinkFactory` | Stream Load 高性能写入 | 两阶段提交、Label 前缀、批量/间隔配置 |
| `ClickHouseSinkFactory` | JDBC 批量写入 ClickHouse | 批量大小、刷新间隔 |
| `KafkaSinkFactory` | 变更事件流转 | Exactly-once、JSON 序列化、主题前缀 |

---

## 配置示例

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
      startup:
        mode: initial  # initial / latest / specific-offset
    tables:
      - name: auth.user
        sinks: [mysql, doris, kafka]
      - name: content.content
        sinks: [doris, clickhouse]
      - name: medgo_shift.doctor_shift
        sinks: [mysql]
  sink:
    mysql:
      enabled: true
      jdbc-url: jdbc:mysql://mysql-sync:3306/drizzlepal_sync
      username: root
      password: secret
      tables:
        - auth_user
        - content_content
    doris:
      enabled: true
      fenodes: doris-fe:8030
      database: drizzlepal_olap
      username: root
      password: secret
    clickhouse:
      enabled: true
      jdbc-url: jdbc:clickhouse://clickhouse:8123/drizzlepal
      username: default
      password: ""
    kafka:
      enabled: true
      bootstrap-servers: kafka:9092
      topic-prefix: drizzlepal.cdc
  execution:
    checkpointing:
      interval-ms: 60000
      mode: EXACTLY_ONCE
      timeout-ms: 600000
      min-pause-ms: 10000
    parallelism:
      default: 8
      max: 32
```

---

## 运行模式

| 模式 | 命令 | 说明 |
|------|------|------|
| `continuous` | `--mode continuous` | 7×24 小时流式运行，DolphinScheduler 守护 |
| `once` | `--mode once` | 单次批量同步（补录/回溯），处理完退出 |
| `health-check` | `--mode health-check` | 验证配置+PG连通性+Sink可达性，退出码 0/1 |

```bash
# 健康检查（DolphinScheduler 定时探活）
java -jar flink-cdc.jar --config application.yml --mode health-check

# 单次补录（指定时间范围）
java -jar flink-cdc.jar --config application.yml --mode once \
  --start-timestamp 1700000000000 --end-timestamp 1700086400000
```

---

## 单元测试

```bash
# 运行模块测试
bash scripts/rebuild-backend.sh --skip-tests flink-cdc

# 测试覆盖
# - SchemaEvolutionHandlerTest: 11 个测试 (INSERT/UPDATE/DELETE、DDL 透传、无效 JSON、类型映射)
# - TableJoinEnrichmentTest: 6 个测试 (维表关联、缓存命中/未命中、TTL 过期)
```

---

## 依赖说明

| 依赖 | 版本 | Scope | 说明 |
|------|------|-------|------|
| `flink-connector-postgres-cdc` | 3.1.0 | compile | Ververica CDC PostgreSQL 源 |
| `flink-connector-kafka` | 3.2.0-1.19 | compile | Kafka Sink |
| `flink-connector-jdbc` | 3.2.0-1.19 | compile | JDBC Sink (MySQL/Doris/ClickHouse) |
| `flink-connector-files` | 1.19.1 | compile | Files Sink (S3/HDFS) |
| `flink-streaming-java` | 1.19.1 | provided | Flink 运行时核心 |
| `flink-clients` | 1.19.1 | provided | Flink 客户端 |
| `jackson-databind` | 2.19.2 | compile | JSON 处理 |
| `jackson-dataformat-yaml` | 2.19.2 | compile | YAML 配置解析 |

> 父 POM `backend/flink/pom.xml` 统一管理版本，`flink-connector-kafka/jdbc` 使用组合版本 `3.2.0-1.19`

---

## DolphinScheduler 集成

### 工作流定义

见 `docs/flink-dolphinscheduler-workflows.json`：

```json
{
  "name": "flink-cdc-pipeline",
  "schedule": "0 2 * * *",
  "params": { "config": "application-prod.yml", "mode": "health-check" },
  "taskDefinitionList": [
    { "name": "flink-cdc-health-check", "taskType": "FLINK", ... }
  ]
}
```

| 工作流 | 调度 | 说明 |
|--------|------|------|
| `flink-cdc-pipeline` | 每天 02:00 | 健康检查 |
| `flink-cdc-backfill` | 手动触发 | 补录 (`mode=once` + 时间范围) |

---

## 监控指标

| 指标 | 说明 | 告警阈值建议 |
|------|------|--------------|
| `checkpoint_duration` | 检查点耗时 | > 5min 告警 |
| `checkpoint_size` | 检查点大小 | 突增告警 |
| `numPendingCheckpoints` | 待完成检查点数 | > 1 告警 |
| `source_records_emitted` | CDC 源吞吐 | 降为 0 告警 |
| `sink_records_sent` | Sink 写入吞吐 | 降为 0 告警 |
| `latency_source_to_sink` | 端到端延迟 | > 5min 告警 |

---

## 常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| 复制槽冲突 | 多作业共用同一 `slot-name` | 每作业独立 `slot-name`，或手动删除旧槽 `SELECT pg_drop_replication_slot('flink_cdc_slot')` |
| DDL 变更未同步 | `publication.autocreate.mode` 不包含新表 | 设为 `filtered` 并确保表在 `tableList` 中，或手动 `ALTER PUBLICATION` |
| Sink 写入失败 | 目标表 Schema 不匹配 | 检查类型映射、开启动态建表、对比源/目标字段 |
| 检查点超时 | 状态过大/网络抖动 | 调大 `timeout-ms`、增大 `min-pause-ms`、检查 MinIO 连通性 |
| 反压严重 | 下游 Sink 慢 | 调大 Sink 批量/并行度、优化目标表索引 |

---

## 相关文档

- [父模块 README](../README.md)
- [架构设计](../../../docs/flink-architecture.md#31-flink-cdc-flink-cdc)
- [DolphinScheduler 集成](../../../docs/flink-dolphinscheduler-integration.md)
- [示例工作流](../../../docs/flink-dolphinscheduler-workflows.json)