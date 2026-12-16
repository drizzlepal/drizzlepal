# Flink 风控引擎模块

**主类**：`com.drizzlepal.flink.risk.RiskEngineJob`

CEP 复杂事件处理 + 多维画像状态后端 + 实时特征工程 + 毫秒级判定

---

## 核心能力

| 能力 | 说明 |
|------|------|
| **CEP 模式检测** | 暴力破解、凭证填充、会话劫持、异地登录、设备指纹变更 |
| **多维画像状态后端** | 用户/设备/IP 画像，RocksDB 状态后端 + TTL 自动过期 |
| **实时特征工程** | 滑动窗口聚合 (1m/5m/15m/1h/1d)，多维计数去重 |
| **毫秒级判定** | 端到端延迟 < 100ms，Keyed State 本地访问 |
| **动态规则热加载** | 无需重启作业，配置变更自动生效 |
| **影子模式** | 新规则先跑影子流量对比准确率再全量切换 |
| **熔断降级** | 外部依赖超时/异常时自动降级为 ALLOW/FLAG |

---

## 架构流程

```
Kafka (风控事件/审计日志/登录日志)
         ↓
Event Parser & Normalizer (统一事件模型 RiskEvent)
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ Feature Engineering (特征工程层)                                   │
├─────────────────────────────────────────────────────────────────┤
│ • 滑动窗口聚合 (1m/5m/15m/1h/1d)                                 │
│ • 用户画像状态 (Keyed State: RocksDB + TTL)                      │
│ • 设备画像状态 (Keyed State: RocksDB + TTL)                      │
│ • IP 画像状态 (Keyed State: RocksDB + TTL)                       │
│ • 实时特征向量输出 (login_count_1m, login_fail_count_15m, ...)   │
└─────────────────────────────────────────────────────────────────┘
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ CEP 复杂事件处理 (模式检测层)                                      │
├─────────────────────────────────────────────────────────────────┤
│ • 暴力破解检测: LOGIN_FAIL{5+} within 15min                      │
│ • 凭证填充检测: LOGIN_FAIL{3+} from diff IPs within 5min        │
│ • 会话劫持检测: SESSION_CREATE + IP_CHANGE within 1min           │
│ • 凭证填充攻击: 多账号同设备/同IP短时登录                         │
│ • 异常设备登录: 新设备 + 敏感操作                                 │
│ • 异地登录: 地理位置跨度异常                                      │
└─────────────────────────────────────────────────────────────────┘
         ↓
┌─────────────────────────────────────────────────────────────────┐
│ Risk Scoring & Decision (评分决策层)                               │
├─────────────────────────────────────────────────────────────────┤
│ • 规则引擎: 登录/注册/交易规则 + CEP 告警                        │
│ • 特征加权评分: 线性模型/树模型                                   │
│ • 动作决策: ALLOW / FLAG / REQUIRE_MFA / REQUIRE_APPROVAL / BLOCK│
│ • 实时下发: Kafka → 风控服务异步消费                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## 关键组件

| 组件 | 职责 | 关键技术点 |
|------|------|------------|
| `RiskEventSource` | Kafka 多源消费 (风控事件/审计日志/登录日志) | `KafkaSource`、多 Topic、消费者组、Offset 管理 |
| `RiskEventParser` / `EventNormalizer` | 多源事件归一化为统一 `RiskEvent` 模型 | JSON 解析、容错、字段映射、纯函数可测 |
| `FeatureEngineering` | 多窗口聚合 + 多维画像状态维护 | `RichFlatMapFunction`、`MapState`、`ValueState`、TTL、`sumWindow`/`countRecent` 纯函数 |
| `ProfileStateBackend` | 画像状态描述符构建 | `MapStateDescriptor`、`ValueStateDescriptor`、`StateTtlConfig` |
| `BruteForceDetector` | CEP 暴力破解检测 | `Pattern<Event, Event>`、`PatternProcessFunction`、用户分组 |
| `CredentialStuffingDetector` | CEP 凭证填充检测 | 设备分组、多 IP 去重、时间窗口 |
| `SessionHijackDetector` | CEP 会话劫持检测 | 会话分组、IP 变更检测、1 分钟窗口 |
| `RiskScorer` | 规则评分 + 动作决策 | 规则引擎、CEP 告警融合、线性评分、动作枚举 |
| `RiskDecisionSink` | 决策下发到 Kafka | `KafkaSink<RiskDecision>`、JSON 序列化、Exactly-once |

---

## 数据模型

### RiskEvent (输入事件)

```java
RiskEvent {
  eventId, eventType, userId, deviceId, sessionId, ip,
  country, city, amount, resourceId, action, tsMs,
  alerts: List<String>,           // CEP 告警类型
  attributes: Map<String, String> // 特征工程写入的窗口统计值
}
```

### RiskDecision (输出决策)

```java
RiskDecision {
  eventId, userId,
  action: ALLOW | FLAG | REQUIRE_MFA | REQUIRE_APPROVAL | BLOCK,
  score: Double,                    // [0, 100]
  reasons: List<String>,            // 命中规则/告警
  tsMs
}
```

---

## 状态模型

### 用户画像 (Keyed by userId)

```java
UserProfileState {
  loginCount1m, loginFailCount15m, uniqueIps1h,
  uniqueDevices1d, lastLoginTime, lastLoginIp,
  lastLoginDevice, loginSuccessRate1d
}
```

### 设备画像 (Keyed by deviceId)

```java
DeviceProfileState {
  userCount1d, loginCount1h, failCount15m,
  ipCount1h, firstSeen, lastSeen
}
```

### IP 画像 (Keyed by ip)

```java
IpProfileState {
  userCount1d, loginCount1h, failCount15m,
  deviceCount1h, country, city, isp, reputationScore
}
```

---

## 配置示例

```yaml
flink:
  risk:
    kafka:
      bootstrap-servers: kafka:9092
      consumer-group: flink-risk-engine
      topics:
        - drizzlepal.risk.events
        - drizzlepal.audit.operation
        - drizzlepal.audit.auth
    state:
      backend: rocksdb
      rocksdb:
        memory-managed: true
        write-buffer-size: "128MB"
      ttl:
        user-profile: 86400000    # 24h
        device-profile: 604800000 # 7d
        ip-profile: 259200000     # 3d
        rule-cache: 3600000       # 1h
    rules:
      login:
        max-failures:
          window-minutes: 15
          threshold: 5
          action: LOCK_ACCOUNT
        geo-anomaly:
          enabled: true
          action: REQUIRE_MFA
        device-change:
          enabled: true
          action: REQUIRE_MFA
        ip-reputation:
          enabled: true
          threshold: 0.7
          action: BLOCK
      register:
        ip-frequency:
          window-minutes: 60
          threshold: 10
          action: BLOCK_IP
        device-reuse:
          enabled: true
          action: FLAG
      transaction:
        large-amount:
          threshold: 10000
          action: REQUIRE_APPROVAL
        high-frequency:
          window-minutes: 5
          threshold: 20
          action: FLAG
        abnormal-payee:
          enabled: true
          action: REQUIRE_APPROVAL
    cep:
      brute-force:
        pattern: "LOGIN_FAIL{5,} within 15 minutes"
        window-minutes: 15
        threshold: 5
      credential-stuffing:
        pattern: "LOGIN_FAIL{3,} from different IPs within 5 minutes"
        window-minutes: 5
        threshold: 3
      session-hijack:
        pattern: "SESSION_CREATE followed by IP_CHANGE within 1 minute"
        window-minutes: 1
        threshold: 1
    features:
      windows:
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
          size-minutes: 60
          slide-minutes: 15
        - name: "1day"
          size-minutes: 1440
          slide-minutes: 60
    execution:
      checkpointing:
        interval-ms: 30000
        mode: EXACTLY_ONCE
        timeout-ms: 300000
        min-pause-ms: 10000
      parallelism:
        default: 8
        max: 32
      restart-strategy:
        type: exponential-delay
        attempts: 10
        delay-ms: 10000
        max-delay-ms: 600000
        reset-backoff-threshold-ms: 3600000
```

---

## 运行模式

| 模式 | 命令 | 说明 |
|------|------|------|
| `continuous` | `--mode continuous` | 7×24 小时流式运行，DolphinScheduler 守护 |
| `health-check` | `--mode health-check` | 验证 Kafka 连通性+状态后端配置，退出码 0/1 |

```bash
# 健康检查（DolphinScheduler 每 5 分钟探活）
java -jar flink-risk.jar --config application.yml --mode health-check
```

---

## 单元测试

```bash
# 运行模块测试
bash scripts/rebuild-backend.sh --skip-tests flink-risk

# 测试覆盖
# - RiskEventParserTest: 6 个测试 (有效/无效/未知字段 JSON)
# - RiskScorerTest: 9 个测试 (大额、最大失败、地理/设备告警、默认 ALLOW)
# - FeatureEngineeringTest: 5 个测试 (MiniCluster 窗口聚合、用户隔离、纯函数)
# - CepDetectorsTest: CEP 模式触发验证
```

---

## 依赖说明

| 依赖 | 版本 | Scope | 说明 |
|------|------|-------|------|
| `flink-cep` | 1.19.1 | provided | CEP 复杂事件处理 |
| `flink-statebackend-rocksdb` | 1.19.1 | provided | RocksDB 状态后端 |
| `flink-connector-kafka` | 3.2.0-1.19 | compile | Kafka 源/汇 |
| `flink-streaming-java` | 1.19.1 | provided | Flink 运行时核心 |
| `flink-clients` | 1.19.1 | provided | Flink 客户端 |

---

## DolphinScheduler 集成

### 工作流定义

```json
{
  "name": "flink-risk-engine",
  "schedule": "0 0/5 * * * ?",
  "params": { "config": "application-prod.yml", "mode": "health-check" },
  "dependencies": ["flink-cdc-pipeline"],
  "taskDefinitionList": [
    { "name": "flink-risk-health-check", "taskType": "FLINK", ... }
  ]
}
```

| 工作流 | 调度 | 依赖 | 说明 |
|--------|------|------|------|
| `flink-risk-engine` | 每 5 分钟 | CDC | 健康检查探活 |

---

## 监控指标

| 指标 | 说明 | 告警阈值建议 |
|------|------|--------------|
| `risk_events_processed` | 处理事件吞吐 | 降为 0 告警 |
| `risk_decisions_emitted` | 决策下发吞吐 | 降为 0 告警 |
| `cep_alerts_generated` | CEP 告警生成数 | 突增告警 |
| `feature_window_latency` | 特征窗口计算延迟 | > 100ms 告警 |
| `decision_latency_e2e` | 端到端决策延迟 | > 100ms 告警 |
| `state_size_bytes` | RocksDB 状态大小 | 突增/超过阈值告警 |

---

## 常见问题

| 问题 | 原因 | 解决 |
|------|------|------|
| 状态过大导致检查点慢 | TTL 配置过长或未生效 | 检查 `StateTtlConfig`、调小 `window-minutes`、启用增量清理 |
| CEP 告警不触发 | Pattern 定义错误或时区问题 | 核对 `Pattern` 语法、确认 `tsMs` 单位毫秒、时区一致 |
| 决策延迟高 | 规则过多/外部依赖慢 | 启用熔断降级、异步规则评估、缓存规则结果 |
| RocksDB OOM | 托管内存不足/写缓冲区过大 | 调大 `memory-managed`、`write-buffer-size`、限制并行度 |
| 告警风暴 | 阈值设置过低 | 调整 `threshold`、启用去重、配置 `window-minutes` |

---

## 相关文档

- [父模块 README](../README.md)
- [架构设计](../../../docs/flink-architecture.md#32-flink-risk-flink-risk)
- [DolphinScheduler 集成](../../../docs/flink-dolphinscheduler-integration.md)
- [示例工作流](../../../docs/flink-dolphinscheduler-workflows.json)