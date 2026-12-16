# Flink 审计流分析模块

**主类**：`com.drizzlepal.flink.audit.AuditAnalyticsJob`

操作审计/认证审计/运行时日志的实时指标、异常检测与告警

---

## 核心能力

| 能力 | 说明 |
|------|------|
| **多粒度实时聚合** | 10s/1m/5m/15m/1h/1d 全覆盖，滑动/翻滚窗口 |
| **CEP 异常检测** | 错误率突增、登录失败突增、异常操作模式、敏感操作异常 |
| **多端 Sink** | MySQL (实时聚合表)、Kafka (实时仪表盘)、Doris (离线分析)、Webhook/Email (实时告警) |
| **告警去重** | 基于 (alert_type, resource_id) 滑动窗口去重，默认 15 分钟 |
| **多租户隔离** | KeyBy tenant_id 物理隔离，资源配额独立 |
| **多源统一消费** | 4 源 Kafka 合流：操作/认证/运行/风控 |

---

## 架构流程

```
Kafka (4 源：操作/认证/运行/风控)
         ↓
AuditEventSource (多源消费，Offset 管理)
         ↓
EventNormalizer (多源事件归一化路由，推断 category)
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ AuditFeatureEngineering (多窗口聚合)                              │
├─────────────────────────────────────────────────────────────────┤
│ • QPS by module/action                                           │
│ • P50/P95/P99 latency by module                                  │
│ • Error rate by module                                           │
│ • Unique users by module                                         │
│ • Top operations by count                                        │
│ • 登录 QPS、成功率、失败原因分布、MFA 触发率、地域分布            │
│ • 日志级别分布、错误突增检测、异常 Top N、服务健康度              │
└─────────────────────────────────────────────────────────────────┘
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ CEP 异常检测 + 告警生成                                           │
├─────────────────────────────────────────────────────────────────┤
│ • 错误率突增: ERROR{10+} within 1min                             │
│ • 登录失败突增: LOGIN_FAIL{20+} within 5min                      │
│ • 异常操作模式: OPERATION{50+} from single user within 1min      │
│ • 敏感操作异常: SENSITIVE_OP{5+} within 10min                    │
└─────────────────────────────────────────────────────────────────┘
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ 多端 Sink + 告警通知                                              │
├─────────────────────────────────────────────────────────────────┤
│ • MetricsSink: MySQL/Kafka/Doris 实时聚合表                      │
│ • AlertsSink: Kafka 告警 + 去重 + Webhook/Email 多渠道           │
└─────────────────────────────────────────────────────────────────┘
```

---

## 关键组件

| 组件 | 职责 | 关键技术点 |
|------|------|------------|
| `AuditEventSource` | 4 源 Kafka 消费 (操作/认证/运行/风控) | `KafkaSource`、多 Topic、消费者组、OffsetInitializer |
| `AuditEventParser` | JSON→AuditEvent，容错、推断 category | 纯函数解析、字段映射、枚举推断、可测 |
| `AuditFeatureEngineering` | 多窗口聚合 (QPS/延迟分位数/错误率/唯一用户) | `WindowedStream`、`AggregateFunction`、`LatencyStats` 百分位数、KeyBy module |
| `AnomalyDetector` | CEP 异常检测 + 告警生成 | `Pattern`、`PatternProcessFunction`、阈值/窗口/严重级配置 |
| `MetricsSink` | MySQL/Kafka/Doris 多端写入 | JDBC Sink (两阶段提交)、KafkaSink (Exactly-once)、Doris Stream Load |
| `AlertsSink` | 实时告警 + 去重 + 多渠道通知 | Keyed State 去重 (alert_type, resource_id)、Kafka/Email/Webhook 多通道 |

---

## 数据模型

### AuditEvent (输入事件)

```java
AuditEvent {
  eventId, category: OPERATION/AUTH/RUNTIME/RISK,
  module, action, userId, tenantId, ip, resourceId,
  level: INFO/WARN/ERROR, success, latencyMs, reason, message, tsMs,
  attributes: Map<String, String>
}
```

### AuditMetrics (聚合指标)

```java
AuditMetrics {
  window, module,
  metrics: Map<String, Double>,  // qps, error_rate, p50/p95/p99, unique_users...
  count, errorCount, uniqueUsers,
  p50, p95, p99, tsMs
}
```

### AuditAlert (告警)

```java
AuditAlert {
  alertId, alertType, severity: HIGH/MEDIUM/LOW,
  resourceId, module, message, count, window, tsMs
}
```

---

## 配置示例

```yaml
flink:
  audit:
    kafka:
      bootstrap-servers: kafka:9092
      consumer-group: flink-audit-analytics
      topics:
        - drizzlepal.audit.operation
        - drizzlepal.audit.auth
        - drizzlepal.audit.runtime
        - drizzlepal.risk.events
    state:
      backend: rocksdb
      rocksdb:
        memory-managed: true
        write-buffer-size: "128MB"
      ttl:
        session-window: 3600000      # 1h
        user-activity: 86400000      # 24h
        alert-cache: 3600000         # 1h
    windows:
      - name: "10s"
        size-seconds: 10
        slide-seconds: 10
      - name: "1min"
        size-minutes: 1
        slide-minutes: 1
      - name: "5min"
        size-minutes: 5
        slide-minutes: 1
      - name: "15min"
        size-minutes: 15
        slide-minutes: 5
      - name: "1hour"
        size-hours: 1
        slide-hours: 1
      - name: "1day"
        size-hours: 24
        slide-hours: 1
    metrics:
      operation:
        - qps_by_module_action
        - latency_p50_p95_p99_by_module
        - error_rate_by_module
        - unique_users_by_module
        - top_operations_by_count
      auth:
        - login_qps
        - login_success_rate
        - login_fail_by_reason
        - mfa_trigger_rate
        - unique_users_logged_in
        - geo_distribution
      runtime:
        - log_level_distribution
        - error_spike_detection
        - exception_top_n
        - service_health_score
    cep:
      error-spike:
        pattern: "ERROR{10+} within 1 minute"
        window-minutes: 1
        threshold: 10
        severity: HIGH
      login-fail-spike:
        pattern: "LOGIN_FAIL{20+} within 5 minutes"
        window-minutes: 5
        threshold: 20
        severity: HIGH
      anomalous-operation:
        pattern: "OPERATION{50+} from single user within 1 minute"
        window-minutes: 1
        threshold: 50
        severity: MEDIUM
      sensitive-operation-anomaly:
        pattern: "SENSITIVE_OP{5+} within 10 minutes"
        window-minutes: 10
        threshold: 5
        severity: HIGH
    alerts:
      channels:
        - type: kafka
          topic: drizzlepal.alerts
        - type: webhook
          url: http://alert-manager:9093/webhook
        - type: email
          url: smtp://alert@drizzlepal.com
      deduplication:
        window-minutes: 15
        key-by: "alert_type,resource_id"
    sink:
      mysql:
        enabled: true
        jdbc-url: jdbc:mysql://mysql:3306/drizzlepal_audit?useSSL=false&serverTimezone=UTC
        username: root
        password: secret
        tables:
          - audit_metrics_10s
          - audit_metrics_1min
          - audit_metrics_1hour
          - audit_alerts
          - audit_sessions
      kafka:
        enabled: true
        bootstrap-servers: kafka:9092
        topics:
          metrics: drizzlepal.audit.metrics.realtime
          alerts: drizzlepal.audit.alerts
      doris:
        enabled: false
        fenodes: doris-fe:8030
        database: drizzlepal_audit
    execution:
      checkpointing:
        interval-ms: 60000
        mode: EXACTLY_ONCE
        timeout-ms: 600000
        min-pause-ms: 30000
      parallelism:
        default: 4
        max: 16
      restart-strategy:
        type: exponential-delay
        attempts: 10
        delay-ms: 30000
        max-delay-ms: 600000
        reset-backoff-threshold-ms: 3600000
```

---

## 运行模式

| 模式 | 命令 | 说明 |
|------|------|------|
| `continuous` | `--mode continuous` | 7×24 小时流式运行，DolphinScheduler 守护 |
| `health-check` | `--mode health-check` | 验证配置+Kafka连通性+Sink可达性，退出码 0/1 |

```bash
# 健康检查（DolphinScheduler 每 10 分钟探活）
java -jar flink-audit.jar --config application.yml --mode health-check
```

---

## 单元测试

```bash
# 运行模块测试
bash scripts/rebuild-backend.sh --skip-tests flink-audit

# 测试覆盖
# - AuditEventParserTest: 9 个测试 (OPERATION/AUTH/RUNTIME 事件、缺失字段、恶意 JSON)
# - PercentileTest: 6 个测试 (P50/P95/P99 样本验证)
# - AuditFeatureEngineeringTest: 3 个测试 (MiniCluster 滑动窗口聚合、模块隔离)
# - AnomalyDetectorTest: CEP 错误突增触发验证
# - AuditConfigTest: 5 个测试 (配置加载、占位符解析、默认值)
```

---

## 依赖说明

| 依赖 | 版本 | Scope | 说明 |
|------|------|-------|------|
| `flink-cep` | 1.19.1 | provided | CEP 异常检测 |
| `flink-statebackend-rocksdb` | 1.19.1 | provided | RocksDB 状态后端 |
| `flink-connector-kafka` | 3.2.0-1.19 | compile | Kafka 源/汇 |
| `flink-streaming-java` | 1.19.1 | provided | Flink 运行时核心 |
| `flink-clients` | 1.19.1 | provided | Flink 客户端 |

---

## DolphinScheduler 集成

### 工作流定义

```json
{
  "name": "flink-audit-analytics",
  "schedule": "0 0/10 * * * ?",
  "params": { "config": "application-prod.yml", "mode": "health-check" },
  "dependencies": ["flink-cdc-pipeline", "flink-risk-engine"],
  "taskDefinitionList": [
    { "name": "flink-audit-health-check", "taskType": "FLINK", ... }
  ]
}
```

| 工作流 | 调度 | 依赖 | 说明 |
|--------|------|------|------|
| `flink-audit-analytics` | 每 10 分钟 | CDC + Risk | 健康检查探活 |

---

## 聚合指标体系

| 类别 | 指标 | 窗口 |
|------|------|------|
| 操作审计 | QPS by module/action, P50/P95/P99 latency, error rate, unique users | 10s/1m/5m/1h |
| 认证审计 | 登录 QPS, 成功率, 失败原因分布, MFA 触发率, 地域分布 | 1m/5m/15m |
| 运行日志 | 日志级别分布, 错误突增检测, 异常 Top N, 服务健康度 | 1m/5m/1h |

---

## CEP 告警规则

| 规则 | Pattern | 窗口 | 阈值 | 严重级 |
|------|---------|------|------|--------|
| error-spike | ERROR{10+} within 1 minute | 1min | 10 | HIGH |
| login-fail-spike | LOGIN_FAIL{20+} within 5 minutes | 5min | 20 | HIGH |
| anomalous-operation | OPERATION{50+} from single user within 1 minute | 1min | 50 | MEDIUM |
| sensitive-operation-anomaly | SENSITIVE_OP{5+} within 10 minutes | 10min | 5 | HIGH |

---

## 监控指标

| 指标 | 说明 | 告警阈值建议 |
|------|------|--------------|
| `audit_events_processed` | 处理事件吞吐 | 降为 0 告警 |
| `audit_metrics_generated` | 聚合指标生成数 | 降为 0 告警 |
| `audit_alerts_generated` | 告警生成数 | 突增告警 |
| `alert_dedup_rate` | 告警去重率 | > 90% 正常 |
| `sink_write_latency` | Sink 写入延迟 | > 5s 告警 |
| `window_aggregation_latency` | 窗口聚合计算延迟 | > 5s 告警 |

---

## 常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| 百分位数计算不准 | `LatencyStats` 样本量不足/合并逻辑错误 | 检查 `tdigest` 合并逻辑、增大样本保留窗口 |
| 告警重复发送 | 去重 Key 冲突/窗口过短 | 核对 `key-by` 字段、调大 `window-minutes` |
| MySQL Sink 写入慢 | 批量大小/连接池配置不当 | 调大 `batch-size`、增大连接池、启用 `rewriteBatchedStatements=true` |
| Kafka 告警积压 | 消费者组未消费/分区不均 | 检查消费者组状态、增加分区、扩容消费者 |
| 多租户数据混淆 | KeyBy tenant_id 缺失 | 确认 `tenantId` 字段非空、KeyBy 正确 |

---

## 相关文档

- [父模块 README](../README.md)
- [架构设计](../../../docs/flink-architecture.md#33-flink-audit-flink-audit)
- [DolphinScheduler 集成](../../../docs/flink-dolphinscheduler-integration.md)
- [示例工作流](../../../docs/flink-dolphinscheduler-workflows.json)