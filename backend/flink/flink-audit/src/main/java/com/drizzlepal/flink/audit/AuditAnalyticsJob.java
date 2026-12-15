package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.cep.AnomalyDetector;
import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.feature.AuditFeatureEngineering;
import com.drizzlepal.flink.audit.model.AuditAlert;
import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.model.AuditMetrics;
import com.drizzlepal.flink.audit.sink.AlertsSink;
import com.drizzlepal.flink.audit.sink.MetricsSink;
import com.drizzlepal.flink.audit.source.AuditEventSource;
import com.drizzlepal.flink.audit.transform.EventNormalizer;

import org.apache.flink.api.common.restartstrategy.RestartStrategies;
import org.apache.flink.contrib.streaming.state.EmbeddedRocksDBStateBackend;
import org.apache.flink.streaming.api.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.DataStreamSource;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Flink 审计流分析作业入口。
 *
 * <p>负责三件事：</p>
 * <ul>
 *   <li>{@code --mode continuous}（默认）：构建并提交「Kafka 四源 → 归一化 → 多窗口指标聚合 → CEP 异常检测
 *       → Kafka/MySQL 多端 Sink」的流式管道；作业内部不做任何自调度，生命周期由 DolphinScheduler 统一编排。</li>
 *   <li>{@code --mode health-check}：只做配置校验与启用项打印，不启动作业，退出码 0 表示健康、1 表示配置有误。</li>
 *   <li>{@code --config &lt;path&gt;}：配置文件路径，默认 {@code application.yml}（相对路径会回退到
 *       {@code src/main/resources/}）。</li>
 * </ul>
 */
public final class AuditAnalyticsJob {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(AuditAnalyticsJob.class);

    /** 默认配置路径。 */
    public static final String DEFAULT_CONFIG_PATH = "application.yml";

    /** 运行模式：持续运行。 */
    public static final String MODE_CONTINUOUS = "continuous";

    /** 运行模式：健康检查。 */
    public static final String MODE_HEALTH_CHECK = "health-check";

    /** 作业名称。 */
    public static final String JOB_NAME = "drizzlepal-flink-audit";

    /** 归一化算子名称。 */
    public static final String NORMALIZER_NAME = "audit-event-normalizer";

    /**
     * 工具类禁止实例化。
     */
    private AuditAnalyticsJob() {
    }

    /**
     * 作业入口。
     *
     * @param args 命令行参数：{@code --config <path>}、{@code --mode continuous|health-check}
     */
    public static void main(String[] args) {
        String configPath = argValue(args, "--config", DEFAULT_CONFIG_PATH);
        String mode = argValue(args, "--mode", MODE_CONTINUOUS);
        AuditAnalyticsConfig config;
        try {
            config = AuditAnalyticsConfig.load(configPath);
        } catch (RuntimeException e) {
            LOG.error("审计作业配置加载失败：{}", configPath, e);
            System.exit(1);
            return;
        }
        if (MODE_HEALTH_CHECK.equalsIgnoreCase(mode)) {
            int code = runHealthCheck(config);
            if (code != 0) {
                System.exit(code);
            }
            return;
        }
        if (!MODE_CONTINUOUS.equalsIgnoreCase(mode)) {
            LOG.error("不支持的运行模式 {}，仅支持 {} 与 {}", mode, MODE_CONTINUOUS, MODE_HEALTH_CHECK);
            System.exit(2);
            return;
        }
        try {
            StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
            buildPipeline(env, config);
            env.execute(JOB_NAME);
        } catch (Exception e) {
            LOG.error("审计流分析作业执行失败", e);
            System.exit(1);
        }
    }

    /**
     * 构建完整审计流分析管道，供生产入口与集成测试共用。
     *
     * @param env    流执行环境
     * @param config 作业配置
     */
    public static void buildPipeline(StreamExecutionEnvironment env, AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.AuditConfig audit = auditConfig(config);
        applyExecutionConfig(env, audit);
        DataStreamSource<String> raw = AuditEventSource.create(env, config);
        DataStream<AuditEvent> events = raw
                .process(new EventNormalizer())
                .name(NORMALIZER_NAME)
                .uid(NORMALIZER_NAME);
        DataStream<AuditMetrics> metrics = AuditFeatureEngineering.enrich(events, config);
        DataStream<AuditAlert> alerts = AnomalyDetector.detect(events, config);
        MetricsSink.create(metrics, config);
        AlertsSink.create(alerts, config);
        LOG.info("审计流分析管道构建完成：主题={}，窗口={}",
                AuditEventSource.topics(config), AuditFeatureEngineering.windowDefinitions(config));
    }

    /**
     * 健康检查模式：校验配置并打印启用的数据源、窗口与 Sink，不启动作业。
     *
     * @param config 作业配置
     * @return 退出码，0 表示健康，1 表示配置有误
     */
    public static int runHealthCheck(AuditAnalyticsConfig config) {
        List<String> problems = validate(config);
        for (String problem : problems) {
            LOG.error("[health-check] 配置问题：{}", problem);
        }
        if (!problems.isEmpty()) {
            LOG.error("[health-check] 配置校验失败，共 {} 项问题，作业未启动", problems.size());
            return 1;
        }
        AuditAnalyticsConfig.AuditConfig audit = auditConfig(config);
        AuditAnalyticsConfig.KafkaConfig kafka = audit.getKafka();
        LOG.info("[health-check] Kafka 源：bootstrap-servers={}，消费组={}，主题={}",
                kafka.getBootstrapServers(), kafka.getConsumerGroup(), kafka.getTopics());
        LOG.info("[health-check] 状态后端：{}，告警缓存 TTL={} ms",
                audit.getState() == null ? "默认" : audit.getState().getBackend(),
                audit.getState() == null || audit.getState().getTtl() == null
                        ? 0L : audit.getState().getTtl().getAlertCache());
        LOG.info("[health-check] 聚合窗口：{}", AuditFeatureEngineering.windowDefinitions(config));
        LOG.info("[health-check] CEP 规则：{}", describeCep(audit.getCep()));
        LOG.info("[health-check] Sink：kafka={}({})，mysql={}({})，doris={}",
                audit.getSink().getKafka().isEnabled(), MetricsSink.metricsTopic(config),
                audit.getSink().getMysql().isEnabled(), audit.getSink().getMysql().getJdbcUrl(),
                audit.getSink().getDoris().isEnabled());
        LOG.info("[health-check] 告警通道：{}，去重窗口={} 分钟",
                AlertsSink.channels(config), AlertsSink.dedupWindowMinutes(config));
        LOG.info("[health-check] 配置校验通过，作业未启动（由 DolphinScheduler 负责投产）");
        return 0;
    }

    /**
     * 校验关键配置项。
     *
     * @param config 作业配置
     * @return 配置问题列表，空列表表示校验通过
     */
    public static List<String> validate(AuditAnalyticsConfig config) {
        List<String> problems = new ArrayList<>();
        if (config == null || config.getFlink() == null || config.getFlink().getAudit() == null) {
            problems.add("缺少 flink.audit 配置节点");
            return problems;
        }
        AuditAnalyticsConfig.AuditConfig audit = config.getFlink().getAudit();
        validateKafka(audit.getKafka(), problems);
        validateWindows(config, problems);
        validateSinks(audit.getSink(), problems);
        return problems;
    }

    /**
     * 解析命令行参数，支持 {@code --name value} 与 {@code --name=value} 两种写法。
     *
     * @param args         命令行参数
     * @param name         参数名
     * @param defaultValue 默认值
     * @return 参数值
     */
    public static String argValue(String[] args, String name, String defaultValue) {
        if (args == null) {
            return defaultValue;
        }
        String prefix = name + "=";
        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            if (arg == null) {
                continue;
            }
            if (arg.equals(name) && index + 1 < args.length) {
                return args[index + 1];
            }
            if (arg.startsWith(prefix)) {
                return arg.substring(prefix.length());
            }
        }
        return defaultValue;
    }

    /**
     * 应用运行时配置：并行度、检查点、重启策略与状态后端。
     *
     * @param env   流执行环境
     * @param audit 审计作业配置
     */
    static void applyExecutionConfig(StreamExecutionEnvironment env, AuditAnalyticsConfig.AuditConfig audit) {
        AuditAnalyticsConfig.ExecutionConfig execution = audit.getExecution();
        if (execution == null) {
            return;
        }
        if (execution.getParallelism() != null) {
            env.setParallelism(Math.max(1, execution.getParallelism().getDefault()));
        }
        AuditAnalyticsConfig.CheckpointingConfig checkpointing = execution.getCheckpointing();
        if (checkpointing != null && checkpointing.getIntervalMs() > 0L) {
            CheckpointingMode mode = "AT_LEAST_ONCE".equalsIgnoreCase(checkpointing.getMode())
                    ? CheckpointingMode.AT_LEAST_ONCE : CheckpointingMode.EXACTLY_ONCE;
            env.enableCheckpointing(checkpointing.getIntervalMs(), mode);
            env.getCheckpointConfig().setCheckpointTimeout(Math.max(1L, checkpointing.getTimeoutMs()));
            env.getCheckpointConfig().setMinPauseBetweenCheckpoints(
                    Math.max(0L, checkpointing.getMinPauseMs()));
        }
        AuditAnalyticsConfig.RestartStrategyConfig restart = execution.getRestartStrategy();
        if (restart != null) {
            env.setRestartStrategy(restartStrategy(restart));
        }
        applyStateBackend(env, audit.getState());
    }

    /**
     * 把配置中的重启策略映射为 Flink 重启策略。
     *
     * @param config 重启策略配置
     * @return Flink 重启策略
     */
    static RestartStrategies.RestartStrategyConfiguration restartStrategy(
            AuditAnalyticsConfig.RestartStrategyConfig config) {
        String type = config.getType() == null ? "" : config.getType().trim().toLowerCase(Locale.ROOT);
        long delayMs = Math.max(1L, config.getDelayMs());
        long maxDelayMs = Math.max(delayMs, config.getMaxDelayMs());
        if (type.contains("none")) {
            return RestartStrategies.noRestart();
        }
        if (type.contains("fixed")) {
            return RestartStrategies.fixedDelayRestart(Math.max(1, config.getAttempts()),
                    Duration.ofMillis(delayMs));
        }
        if (type.contains("failure")) {
            return RestartStrategies.failureRateRestart(Math.max(1, config.getAttempts()),
                    Duration.ofMillis(delayMs), Duration.ofMillis(maxDelayMs));
        }
        return RestartStrategies.exponentialDelayRestart(Duration.ofMillis(delayMs),
                Duration.ofMillis(maxDelayMs), 1.5D,
                Duration.ofMillis(Math.max(1L, config.getResetBackoffThresholdMs())), 1.0D);
    }

    /**
     * 按配置启用 RocksDB 状态后端，不可用时回退默认后端并告警。
     *
     * @param env   流执行环境
     * @param state 状态后端配置
     */
    static void applyStateBackend(StreamExecutionEnvironment env, AuditAnalyticsConfig.StateConfig state) {
        if (state == null || state.getBackend() == null
                || !"rocksdb".equalsIgnoreCase(state.getBackend().trim())) {
            return;
        }
        try {
            env.setStateBackend(new EmbeddedRocksDBStateBackend(true));
            LOG.info("已启用 RocksDB 状态后端（增量检查点）");
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("RocksDB 状态后端不可用，回退默认状态后端：{}", e.getMessage());
        }
    }

    /**
     * 校验 Kafka 源配置。
     *
     * @param kafka    Kafka 配置
     * @param problems 问题列表
     */
    private static void validateKafka(AuditAnalyticsConfig.KafkaConfig kafka, List<String> problems) {
        if (kafka == null) {
            problems.add("缺少 flink.audit.kafka 配置节点");
            return;
        }
        if (isBlank(kafka.getBootstrapServers())) {
            problems.add("flink.audit.kafka.bootstrap-servers 不能为空");
        }
        if (isBlank(kafka.getConsumerGroup())) {
            problems.add("flink.audit.kafka.consumer-group 不能为空");
        }
        if (kafka.getTopics() == null || kafka.getTopics().isEmpty()) {
            problems.add("flink.audit.kafka.topics 至少配置一个审计主题");
        }
    }

    /**
     * 校验聚合窗口配置。
     *
     * @param config   作业配置
     * @param problems 问题列表
     */
    private static void validateWindows(AuditAnalyticsConfig config, List<String> problems) {
        for (AuditFeatureEngineering.WindowDefinition definition
                : AuditFeatureEngineering.windowDefinitions(config)) {
            if (definition.slideMs > definition.sizeMs) {
                problems.add("窗口 " + definition.name + " 的滑动步长大于窗口大小");
            }
        }
    }

    /**
     * 校验 Sink 配置。
     *
     * @param sink     Sink 配置
     * @param problems 问题列表
     */
    private static void validateSinks(AuditAnalyticsConfig.SinkConfig sink, List<String> problems) {
        if (sink == null) {
            problems.add("缺少 flink.audit.sink 配置节点");
            return;
        }
        boolean kafkaEnabled = sink.getKafka() != null && sink.getKafka().isEnabled();
        boolean mysqlEnabled = sink.getMysql() != null && sink.getMysql().isEnabled();
        boolean dorisEnabled = sink.getDoris() != null && sink.getDoris().isEnabled();
        if (!kafkaEnabled && !mysqlEnabled && !dorisEnabled) {
            problems.add("未启用任何 Sink（kafka/mysql/doris 均为 false）");
        }
        if (kafkaEnabled) {
            if (isBlank(sink.getKafka().getBootstrapServers())) {
                problems.add("flink.audit.sink.kafka.bootstrap-servers 不能为空");
            }
            if (sink.getKafka().getTopics() == null || isBlank(sink.getKafka().getTopics().getMetrics())) {
                problems.add("flink.audit.sink.kafka.topics.metrics 不能为空");
            }
            if (sink.getKafka().getTopics() == null || isBlank(sink.getKafka().getTopics().getAlerts())) {
                problems.add("flink.audit.sink.kafka.topics.alerts 不能为空");
            }
        }
        if (mysqlEnabled && isBlank(sink.getMysql().getJdbcUrl())) {
            problems.add("flink.audit.sink.mysql.jdbc-url 不能为空");
        }
    }

    /**
     * 描述 CEP 规则启用情况。
     *
     * @param cep CEP 配置
     * @return 规则描述
     */
    private static String describeCep(AuditAnalyticsConfig.CepConfig cep) {
        if (cep == null) {
            return "[]";
        }
        List<String> rules = new ArrayList<>();
        rules.add(rule("error-spike", cep.getErrorSpike()));
        rules.add(rule("login-fail-spike", cep.getLoginFailSpike()));
        rules.add(rule("anomalous-operation", cep.getAnomalousOperation()));
        rules.add(rule("sensitive-operation-anomaly", cep.getSensitiveOperationAnomaly()));
        return rules.toString();
    }

    /**
     * 格式化单条 CEP 规则描述。
     *
     * @param name   规则名称
     * @param config 规则配置
     * @return 规则描述
     */
    private static String rule(String name, AuditAnalyticsConfig.CepPatternConfig config) {
        if (config == null) {
            return name + "{default}";
        }
        return name + "{threshold=" + config.getThreshold() + ", window=" + config.getWindowMinutes()
                + "min, severity=" + config.getSeverity() + "}";
    }

    /**
     * 提取审计作业配置。
     *
     * @param config 作业配置
     * @return 审计作业配置
     */
    private static AuditAnalyticsConfig.AuditConfig auditConfig(AuditAnalyticsConfig config) {
        if (config == null || config.getFlink() == null || config.getFlink().getAudit() == null) {
            throw new IllegalArgumentException("配置缺少 flink.audit 节点");
        }
        return config.getFlink().getAudit();
    }

    /**
     * 判断字符串是否为空。
     *
     * @param value 待检查字符串
     * @return 空或空白返回 {@code true}
     */
    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
