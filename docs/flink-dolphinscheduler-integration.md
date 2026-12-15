# Flink + DolphinScheduler 集成实施指南

## 1. 核心原则

**Flink 作业不再使用内部 `@Scheduled` / `Timer` / `ScheduledExecutorService` 进行调度**，完全交由 **DolphinScheduler** 统一编排。

### 原因
- 统一调度视图：所有批处理/流处理/定时任务在同一平台可视化管理
- 依赖编排：Flink 作业间、Flink 与 Spark/SQL/Shell 任务间的依赖关系统一建模
- 补录/回溯：DolphinScheduler 原生支持指定时间范围数据补录
- 版本管理：工作流版本控制，一键回滚
- 资源隔离：队列/租户/优先级精细化控制

---

## 2. 作业模式对比

| 维度 | Flink 内部调度 | DolphinScheduler 编排 |
|------|----------------|----------------------|
| 触发方式 | `@Scheduled` / cron | DolphinScheduler Master 分发 |
| 依赖管理 | 代码硬编码 / 外部系统 | 可视化 DAG 拖拽 |
| 补录能力 | 需自行实现 | 原生支持时间范围补录 |
| 版本管理 | 镜像 Tag | 工作流版本 + 一键回滚 |
| 监控告警 | Flink UI + 自建 | DolphinScheduler 原生 + 多渠道 |
| 资源管理 | K8s HPA / 手动 | 队列/租户/权重/配额 |

---

## 3. Flink 作业改造要点

### 3.1 移除内部调度代码

**Before (flink-cdc/src/main/java/.../AuditIngestSchedulerInfraConfig.java):**
```java
@Component
public class AuditIngestSchedulerInfraConfig {
    @Scheduled(fixedDelayString = "${drizzlepal.audit.flush-interval-ms:2000}")
    public void flushPending() { ... }

    @Scheduled(cron = "0 30 3 * * *")
    public void cleanupRetention() { ... }
}
```

**After: 删除所有 `@Scheduled` 方法，仅保留业务逻辑入口**
```java
@Component
public class AuditIngestService {  // 重命名为 Service，非 Scheduler
    public int flushPending() { ... }           // 供 DolphinScheduler 触发
    public long cleanupRetention() { ... }
    public void createFuturePartitions(int months) { ... }
    public void detachOldPartitions(int retainMonths) { ... }
}
```

### 3.2 暴露标准化入口点

每个 Flink 作业提供 **单一 main 入口**，通过参数区分运行模式：

```java
public class CdcPipelineJob {
    public static void main(String[] args) throws Exception {
        ParameterTool params = ParameterTool.fromArgs(args);
        String mode = params.get("mode", "continuous");  // continuous | once | health-check

        switch (mode) {
            case "continuous":
                runContinuousPipeline(env, config);   // 7x24 小时流式运行
                break;
            case "once":
                runBatchOnce(env, config);            // 单次批量同步（补录用）
                break;
            case "health-check":
                runHealthCheck(env, config);          // 存活探针
                break;
        }
    }
}
```

### 3.3 配置外部化

所有调度相关参数**从代码移至配置文件**，DolphinScheduler 运行时注入：

```yaml
# application-prod.yml (由 DolphinScheduler 运行时挂载/环境变量注入)
flink:
  cdc:
    postgres:
      hostname: ${POSTGRES_HOST}
      password: ${POSTGRES_PASSWORD}
    sink:
      mysql:
        jdbc-url: ${MYSQL_JDBC}
```

---

## 4. DolphinScheduler 工作流定义

### 4.1 Flink CDC 工作流

```json
{
  "name": "flink-cdc-pipeline",
  "project": "drizzlepal",
  "description": "PostgreSQL CDC 实时同步管道",
  "timeout": 0,  // 流式作业无超时
  "tenant": "prod",
  "schedule": "0 2 * * *",  // 每天 02:00 健康检查
  "tasks": [
    {
      "name": "health-check",
      "type": "FLINK",
      "params": {
        "flinkVersion": "1.19",
        "deployMode": "application",
        "jobJar": "s3://flink-jars/drizzlepal-flink-cdc-1.5.52.jar",
        "entryClass": "com.drizzlepal.flink.cdc.CdcPipelineJob",
        "programArgs": "--config application-prod.yml --mode health-check",
        "jobManagerMemory": "2048",
        "taskManagerMemory": "4096",
        "parallelism": 8,
        "slotSharing": true,
        "savepointPath": "s3://flink-savepoints/drizzlepal/cdc/"
      }
    },
    {
      "name": "monitor-lag",
      "type": "SHELL",
      "params": {
        "script": "kafka-consumer-groups.sh --bootstrap-server $KAFKA_BOOTSTRAP --group flink-cdc-group --describe | awk '$6 > 100000 {print $0}'"
      },
      "depends": ["health-check"]
    }
  ],
  "alert": {
    "email": ["data-team@drizzlepal.com"],
    "webhook": "https://alert-webhook.drizzlepal.com/flink-cdc"
  }
}
```

### 4.2 Flink Risk 工作流

```json
{
  "name": "flink-risk-engine",
  "project": "drizzlepal",
  "description": "实时风控引擎",
  "timeout": 0,
  "tenant": "prod",
  "schedule": "0 0/5 * * * ?",  // 每 5 分钟健康检查
  "tasks": [
    {
      "name": "risk-engine",
      "type": "FLINK",
      "params": {
        "flinkVersion": "1.19",
        "deployMode": "application",
        "jobJar": "s3://flink-jars/drizzlepal-flink-risk-1.5.52.jar",
        "entryClass": "com.drizzlepal.flink.risk.RiskEngineJob",
        "programArgs": "--config application-prod.yml --mode health-check",
        "jobManagerMemory": "2048",
        "taskManagerMemory": "4096",
        "parallelism": 16,
        "slotSharing": true,
        "savepointPath": "s3://flink-savepoints/drizzlepal/risk/"
      }
    },
    {
      "name": "check-rule-hot-reload",
      "type": "HTTP",
      "params": {
        "url": "http://risk-engine:8082/rules/reload",
        "method": "POST",
        "condition": "${task_instance_state} == 'SUCCESS'"
      },
      "depends": ["risk-engine"]
    }
  ],
  "alert": {
    "email": ["risk-team@drizzlepal.com"],
    "webhook": "https://alert-webhook.drizzlepal.com/flink-risk",
    "dingtalk": "https://oapi.dingtalk.com/robot/send?access_token=xxx"
  }
}
```

### 4.3 Flink Audit 工作流

```json
{
  "name": "flink-audit-analytics",
  "project": "drizzlepal",
  "description": "审计流实时分析与告警",
  "timeout": 0,
  "tenant": "prod",
  "schedule": "0 0/10 * * * ?",
  "tasks": [
    {
      "name": "audit-analytics",
      "type": "FLINK",
      "params": {
        "flinkVersion": "1.19",
        "deployMode": "application",
        "jobJar": "s3://flink-jars/drizzlepal-flink-audit-1.5.52.jar",
        "entryClass": "com.drizzlepal.flink.audit.AuditAnalyticsJob",
        "programArgs": "--config application-prod.yml --mode health-check",
        "jobManagerMemory": "2048",
        "taskManagerMemory": "4096",
        "parallelism": 8,
        "savepointPath": "s3://flink-savepoints/drizzlepal/audit/"
      }
    },
    {
      "name": "check-alert-dedup",
      "type": "SQL",
      "params": {
        "datasource": "mysql-audit",
        "sql": "SELECT COUNT(*) FROM audit_alerts WHERE created_at > NOW() - INTERVAL 1 HOUR AND status = 'PENDING' HAVING COUNT(*) > 100"
      },
      "depends": ["audit-analytics"]
    }
  ]
}
```

### 4.4 补录工作流 (按需触发)

```json
{
  "name": "flink-cdc-backfill",
  "project": "drizzlepal",
  "description": "CDC 历史数据补录",
  "timeout": 7200,
  "tenant": "prod",
  "schedule": null,  // 手动触发
  "params": [
    {"name": "startDate", "type": "DATE", "required": true},
    {"name": "endDate", "type": "DATE", "required": true},
    {"name": "tables", "type": "STRING", "default": "all"}
  ],
  "tasks": [
    {
      "name": "cdc-backfill",
      "type": "FLINK",
      "params": {
        "flinkVersion": "1.19",
        "deployMode": "application",
        "jobJar": "s3://flink-jars/drizzlepal-flink-cdc-1.5.52.jar",
        "entryClass": "com.drizzlepal.flink.cdc.CdcPipelineJob",
        "programArgs": "--config application-prod.yml --mode once --start-date ${startDate} --end-date ${endDate} --tables ${tables}",
        "jobManagerMemory": "4096",
        "taskManagerMemory": "8192",
        "parallelism": 16
      }
    }
  ]
}
```

---

## 5. DolphinScheduler 资源配置

### 5.1 资源队列
```yaml
# DolphinScheduler 资源队列配置 (资源中心 -> 资源队列)
queues:
  - name: "flink-prod"
    weight: 50
    maxRunningTasks: 10
    description: "生产环境 Flink 作业队列"
  - name: "flink-backfill"
    weight: 10
    maxRunningTasks: 3
    description: "补录专用队列，低优先级"
  - name: "flink-dev"
    weight: 5
    maxRunningTasks: 5
    description: "开发/测试环境"
```

### 5.2 租户与用户
```yaml
tenants:
  - name: "prod"
    queue: "flink-prod"
    users:
      - name: "flink-admin"
        roles: ["ADMIN", "OPERATOR"]
      - name: "data-engineer"
        roles: ["OPERATOR", "VIEWER"]
      - name: "risk-team"
        roles: ["OPERATOR"]  # 仅可操作 risk 相关工作流
  - name: "dev"
    queue: "flink-dev"
    users:
      - name: "dev-user"
        roles: ["OPERATOR", "VIEWER"]
```

---

## 6. 监控与告警集成

### 6.1 DolphinScheduler 内置监控
```yaml
# DolphinScheduler 监控配置 (conf/alert.properties)
alert.email.server.host=smtp.drizzlepal.com
alert.email.server.port=587
alert.email.sender=dolphinscheduler@drizzlepal.com
alert.webhook.url=https://alert-webhook.drizzlepal.com/dolphinscheduler
alert.dingtalk.url=https://oapi.dingtalk.com/robot/send?access_token=xxx
```

### 6.2 关键指标告警规则

| 告警名称 | 触发条件 | 严重级 | 通知渠道 |
|----------|----------|--------|----------|
| `flink_job_stopped` | 作业状态 != RUNNING 持续 1 分钟 | P0 | 电话+短信+钉钉 |
| `flink_checkpoint_failed` | 5 分钟内检查点失败率 > 10% | P1 | 邮件+钉钉 |
| `flink_backpressure_high` | 任务反压比例 > 80% 持续 5 分钟 | P1 | 钉钉+Webhook |
| `kafka_consumer_lag_high` | consumer_lag > 100,000 持续 10 分钟 | P2 | 邮件 |
| `flink_job_restart_loop` | 10 分钟内重启 > 5 次 | P1 | 钉钉+短信 |

### 6.3 Grafana 仪表盘集成
```json
{
  "dashboard": {
    "title": "Drizzlepal Flink 作业监控",
    "panels": [
      {
        "title": "作业运行状态",
        "type": "stat",
        "targets": [{"expr": "flink_jobmanager_job_status{job_name=~'drizzlepal.*'}"}]
      },
      {
        "title": "检查点耗时趋势",
        "type": "graph",
        "targets": [{"expr": "flink_jobmanager_job_last_checkpoint_duration{job_name=~'drizzlepal.*'}"}]
      },
      {
        "title": "Kafka 消费延迟",
        "type": "graph",
        "targets": [{"expr": "kafka_consumergroup_lag{group=~'flink-.*'}"}]
      ],
      {
        "title": "反压比例",
        "type": "heatmap",
        "targets": [{"expr": "flink_taskmanager_job_task_backPressureRatio{job_name=~'drizzlepal.*'}"}]
      }
    ]
  }
}
```

---

## 7. 部署清单

### 7.1 Flink 作业镜像构建
```dockerfile
# Dockerfile.flink-cdc
FROM flink:1.19.1-scala_2.12-java17
COPY drizzlepal-flink-cdc-1.5.52.jar /opt/flink/usrlib/
COPY application-prod.yml /opt/flink/conf/
ENV FLINK_ENV_JAVA_OPTS="-Xms2g -Xmx4g -XX:+UseG1GC"
ENTRYPOINT ["flink", "run-application", \
  "-Dflink.config.dir=/opt/flink/conf", \
  "-c", "com.drizzlepal.flink.cdc.CdcPipelineJob", \
  "/opt/flink/usrlib/drizzlepal-flink-cdc-1.5.52.jar"]
```

### 7.2 Kubernetes 部署 (Flink Kubernetes Operator)
```yaml
apiVersion: flink.apache.org/v1beta1
kind: FlinkDeployment
metadata:
  name: drizzlepal-flink-cdc
  namespace: flink
spec:
  image: harbor.drizzlepal.com/flink/flink-cdc:1.5.52
  flinkVersion: v1_19
  flinkConfiguration:
    taskmanager.memory.process.size: "4g"
    parallelism.default: "8"
    execution.checkpointing.interval: "60s"
    state.backend: rocksdb
    state.backend.incremental: "true"
    high-availability: kubernetes
    high-availability.storageDir: s3://flink-ha/drizzlepal/cdc/
  serviceAccount: flink-service-account
  jobManager:
    resource:
      memory: "2048m"
      cpu: 1
    replicas: 2
  taskManager:
    resource:
      memory: "4096m"
      cpu: 2
    replicas: 4
  job:
    jarURI: "s3://flink-jars/drizzlepal-flink-cdc-1.5.52.jar"
    entryClass: "com.drizzlepal.flink.cdc.CdcPipelineJob"
    args: ["--config", "application-prod.yml", "--mode", "continuous"]
    state: "running"
    savepointTriggerNonce: 0
```

---

## 8. 迁移检查清单

- [ ] 删除所有 Flink 作业内的 `@Scheduled` / `Timer` / `ScheduledExecutorService` 代码
- [ ] 重构作业入口：支持 `--mode continuous|once|health-check`
- [ ] 将调度参数 (cron/fixedDelay) 移至 DolphinScheduler 工作流定义
- [ ] 将调度相关配置外部化为环境变量/配置文件
- [ ] 编写 DolphinScheduler 工作流 JSON 定义 (CDC/Risk/Audit/Backfill)
- [ ] 配置 DolphinScheduler 资源队列/租户/用户
- [ ] 配置 DolphinScheduler 告警渠道 (邮件/钉钉/Webhook)
- [ ] 建立 Grafana 监控仪表盘
- [ ] 编写运维手册：启停/补录/Savepoint/回滚/扩容
- [ ] 进行灰度发布验证：先跑影子流量对比

---

## 9. 变更记录

| 版本 | 日期 | 变更内容 | 作者 |
|------|------|----------|------|
| 1.0.0 | 2024-12-15 | 初始版本：Flink + DolphinScheduler 集成方案 | AI Assistant |

---

*文档维护：基础设施团队 | 最后更新：2024-12-15*