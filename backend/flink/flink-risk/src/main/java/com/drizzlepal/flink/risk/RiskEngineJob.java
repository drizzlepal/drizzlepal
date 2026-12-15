package com.drizzlepal.flink.risk;

import com.drizzlepal.flink.risk.cep.BruteForceDetector;
import com.drizzlepal.flink.risk.cep.CredentialStuffingDetector;
import com.drizzlepal.flink.risk.cep.SessionHijackDetector;
import com.drizzlepal.flink.risk.config.ConfigPlaceholders;
import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.feature.FeatureEngineering;
import com.drizzlepal.flink.risk.model.RiskDecision;
import com.drizzlepal.flink.risk.model.RiskEvent;
import com.drizzlepal.flink.risk.scoring.RiskScorer;
import com.drizzlepal.flink.risk.sink.RiskDecisionSink;
import com.drizzlepal.flink.risk.source.RiskEventSource;
import com.drizzlepal.flink.risk.transform.EventNormalizer;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.api.common.restartstrategy.RestartStrategies;
import org.apache.flink.contrib.streaming.state.EmbeddedRocksDBStateBackend;
import org.apache.flink.streaming.api.CheckpointingMode;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.datastream.DataStreamSource;
import org.apache.flink.streaming.api.datastream.KeyedStream;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.CheckpointConfig;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 风控引擎作业入口：负责配置装载、健康检查与流式 DAG 装配。
 *
 * <p>支持两种运行模式：
 * <ul>
 *     <li>{@code continuous}（默认）：提交常驻流式作业，作业内部不做任何调度，
 *     由 DolphinScheduler 在外部负责任务编排与拉起；</li>
 *     <li>{@code health-check}：只校验配置、Kafka 引导地址与状态后端参数，
 *     记录检查结果后以退出码 0/1 结束，不启动作业。</li>
 * </ul>
 *
 * <p>命令行参数：{@code --config <path>}（默认 {@code application.yml}）、
 * {@code --mode continuous|health-check}，也支持 {@code --config=path} 写法。
 */
public final class RiskEngineJob {

    /** 常驻流式模式。 */
    public static final String MODE_CONTINUOUS = "continuous";

    /** 健康检查模式。 */
    public static final String MODE_HEALTH_CHECK = "health-check";

    /** 配置路径参数名。 */
    public static final String ARG_CONFIG = "config";

    /** 运行模式参数名。 */
    public static final String ARG_MODE = "mode";

    /** 默认配置路径。 */
    public static final String DEFAULT_CONFIG_PATH = "application.yml";

    /** 作业名称。 */
    public static final String JOB_NAME = "drizzlepal-flink-risk-engine";

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(RiskEngineJob.class);

    private RiskEngineJob() {
    }

    /**
     * 作业入口。
     *
     * @param args 命令行参数
     * @throws Exception 作业提交异常
     */
    public static void main(String[] args) throws Exception {
        Map<String, String> params = parseArgs(args);
        String configPath = params.getOrDefault(ARG_CONFIG, DEFAULT_CONFIG_PATH);
        String mode = params.getOrDefault(ARG_MODE, MODE_CONTINUOUS);
        RiskEngineConfig config = RiskEngineConfig.load(configPath);
        LOG.info("风控引擎启动：config={}, mode={}", configPath, mode);
        if (MODE_HEALTH_CHECK.equalsIgnoreCase(mode)) {
            boolean healthy = healthCheck(config);
            System.exit(healthy ? 0 : 1);
            return;
        }
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        configureEnvironment(env, config);
        buildPipeline(env, config);
        env.execute(JOB_NAME);
    }

    /**
     * 解析命令行参数，支持 {@code --key value} 与 {@code --key=value} 两种写法。
     *
     * @param args 命令行参数
     * @return 参数映射
     */
    public static Map<String, String> parseArgs(String[] args) {
        Map<String, String> params = new HashMap<>();
        if (args == null) {
            return params;
        }
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg == null || !arg.startsWith("--")) {
                continue;
            }
            String body = arg.substring(2);
            int separator = body.indexOf('=');
            if (separator > 0) {
                params.put(body.substring(0, separator), body.substring(separator + 1));
            } else if (i + 1 < args.length && args[i + 1] != null && !args[i + 1].startsWith("--")) {
                params.put(body, args[++i]);
            } else {
                params.put(body, "true");
            }
        }
        return params;
    }

    /**
     * 执行健康检查：校验配置完整性、Kafka 引导地址可解析性与状态后端参数。
     *
     * @param config 风控引擎配置
     * @return 全部校验通过返回 {@code true}
     */
    public static boolean healthCheck(RiskEngineConfig config) {
        List<String> problems = validate(config);
        if (problems.isEmpty()) {
            RiskEngineConfig.RiskConfig risk = config.getFlink().getRisk();
            LOG.info("风控引擎健康检查通过：kafka={}, topics={}, state={}, 并行度={}",
                    ConfigPlaceholders.resolve(risk.getKafka().getBootstrapServers()),
                    risk.getKafka().getTopics(),
                    risk.getState() == null ? "default" : risk.getState().getBackend(),
                    risk.getExecution() == null || risk.getExecution().getParallelism() == null
                            ? "default" : risk.getExecution().getParallelism().getDefault());
            return true;
        }
        for (String problem : problems) {
            LOG.error("风控引擎健康检查失败：{}", problem);
        }
        return false;
    }

    /**
     * 校验配置，返回全部问题描述（空列表表示健康）。
     *
     * @param config 风控引擎配置
     * @return 问题列表
     */
    public static List<String> validate(RiskEngineConfig config) {
        List<String> problems = new ArrayList<>();
        if (config == null || config.getFlink() == null || config.getFlink().getRisk() == null) {
            problems.add("配置缺少 flink.risk 节点");
            return problems;
        }
        RiskEngineConfig.RiskConfig risk = config.getFlink().getRisk();
        validateKafka(risk.getKafka(), problems);
        validateState(risk.getState(), problems);
        validateRules(risk.getRules(), problems);
        validateCep(risk.getCep(), problems);
        validateFeatures(risk.getFeatures(), problems);
        validateExecution(risk.getExecution(), problems);
        return problems;
    }

    /**
     * 按配置调整执行环境：并行度、检查点、重启策略与 RocksDB 状态后端。
     *
     * @param env    执行环境
     * @param config 风控引擎配置
     */
    public static void configureEnvironment(StreamExecutionEnvironment env, RiskEngineConfig config) {
        RiskEngineConfig.RiskConfig risk = config.getFlink().getRisk();
        RiskEngineConfig.ExecutionConfig execution = risk.getExecution();
        if (execution != null) {
            applyParallelism(env, execution.getParallelism());
            applyCheckpointing(env, execution.getCheckpointing());
            applyRestartStrategy(env, execution.getRestartStrategy());
        }
        RiskEngineConfig.StateConfig state = risk.getState();
        if (state != null && "rocksdb".equalsIgnoreCase(state.getBackend())) {
            env.setStateBackend(new EmbeddedRocksDBStateBackend(true));
            LOG.info("状态后端：RocksDB（增量检查点），内存托管={}",
                    state.getRocksdb() == null || state.getRocksdb().isMemoryManaged());
        }
    }

    /**
     * 装配核心决策链路：归一化 → 特征工程 → CEP 告警回灌 → 规则评分。
     *
     * <p>该方法不绑定数据源，测试可传入 {@code env.fromData(...)} 构造的有界事件流。
     *
     * @param rawEvents 原始 JSON 事件流
     * @param config    风控引擎配置
     * @return 决策流
     */
    public static DataStream<RiskDecision> buildDecisionStream(DataStream<String> rawEvents,
                                                               RiskEngineConfig config) {
        SingleOutputStreamOperator<RiskEvent> normalized = rawEvents
                .process(new EventNormalizer())
                .returns(TypeInformation.of(RiskEvent.class))
                .name("event-normalizer")
                .uid("event-normalizer");
        SingleOutputStreamOperator<RiskEvent> enriched = FeatureEngineering.enrich(normalized, config);
        RiskEngineConfig.RiskConfig risk = config.getFlink().getRisk();
        RiskEngineConfig.CepConfig cep = risk == null ? null : risk.getCep();
        KeyedStream<RiskEvent, String> byUser = enriched.keyBy(RiskEvent::getUserId);
        SingleOutputStreamOperator<RiskEvent> bruteForce = BruteForceDetector.attach(byUser,
                cep == null ? null : cep.getBruteForce());
        SingleOutputStreamOperator<RiskEvent> credentialStuffing = CredentialStuffingDetector.attach(byUser,
                cep == null ? null : cep.getCredentialStuffing());
        SingleOutputStreamOperator<RiskEvent> sessionHijack = SessionHijackDetector.attach(
                enriched.keyBy(RiskEvent::getSessionId), cep == null ? null : cep.getSessionHijack());
        DataStream<RiskEvent> withAlerts = enriched.union(bruteForce, credentialStuffing, sessionHijack);
        return withAlerts.process(new RiskScorer(config))
                .returns(TypeInformation.of(RiskDecision.class))
                .name("risk-scorer")
                .uid("risk-scorer");
    }

    /**
     * 装配完整作业：Kafka 源 → 决策链路 → Kafka 决策汇。
     *
     * @param env    执行环境
     * @param config 风控引擎配置
     */
    public static void buildPipeline(StreamExecutionEnvironment env, RiskEngineConfig config) {
        DataStreamSource<String> rawEvents = RiskEventSource.create(env, config);
        buildDecisionStream(rawEvents, config)
                .sinkTo(RiskDecisionSink.create(config))
                .name("risk-decision-sink")
                .uid("risk-decision-sink");
    }

    /**
     * 校验 Kafka 源配置。
     *
     * @param kafka    Kafka 配置
     * @param problems 问题列表
     */
    private static void validateKafka(RiskEngineConfig.KafkaConfig kafka, List<String> problems) {
        if (kafka == null) {
            problems.add("缺少 flink.risk.kafka 配置");
            return;
        }
        String servers = ConfigPlaceholders.resolve(kafka.getBootstrapServers());
        if (servers == null || servers.isBlank()) {
            problems.add("kafka.bootstrap-servers 为空");
        } else {
            for (String server : servers.split(",")) {
                String candidate = server.trim();
                if (!candidate.isEmpty() && !resolvable(candidate)) {
                    problems.add("Kafka 地址无法解析或端口非法: " + candidate);
                }
            }
        }
        if (kafka.getTopics() == null || kafka.getTopics().isEmpty()) {
            problems.add("kafka.topics 为空");
        }
        if (kafka.getConsumerGroup() == null || kafka.getConsumerGroup().isBlank()) {
            problems.add("kafka.consumer-group 为空");
        }
    }

    /**
     * 校验状态后端与 TTL 配置。
     *
     * @param state    状态配置
     * @param problems 问题列表
     */
    private static void validateState(RiskEngineConfig.StateConfig state, List<String> problems) {
        if (state == null) {
            problems.add("缺少 flink.risk.state 配置");
            return;
        }
        String backend = state.getBackend() == null ? "" : state.getBackend().trim().toLowerCase(Locale.ROOT);
        if (!"rocksdb".equals(backend) && !"hashmap".equals(backend)) {
            problems.add("不支持的状态后端: " + state.getBackend() + "（仅支持 rocksdb / hashmap）");
        }
        RiskEngineConfig.TtlConfig ttl = state.getTtl();
        if (ttl == null) {
            problems.add("缺少 flink.risk.state.ttl 配置");
            return;
        }
        if (ttl.getUserProfile() <= 0L) {
            problems.add("state.ttl.user-profile 必须大于 0");
        }
        if (ttl.getDeviceProfile() <= 0L) {
            problems.add("state.ttl.device-profile 必须大于 0");
        }
        if (ttl.getIpProfile() <= 0L) {
            problems.add("state.ttl.ip-profile 必须大于 0");
        }
    }

    /**
     * 校验规则配置。
     *
     * @param rules    规则配置
     * @param problems 问题列表
     */
    private static void validateRules(RiskEngineConfig.RulesConfig rules, List<String> problems) {
        if (rules == null) {
            problems.add("缺少 flink.risk.rules 配置");
            return;
        }
        RiskEngineConfig.LoginRules login = rules.getLogin();
        if (login == null || login.getMaxFailures() == null) {
            problems.add("缺少 rules.login.max-failures 配置");
        } else if (login.getMaxFailures().getThreshold() <= 0) {
            problems.add("rules.login.max-failures.threshold 必须大于 0");
        }
        RiskEngineConfig.TransactionRules transaction = rules.getTransaction();
        if (transaction == null || transaction.getLargeAmount() == null) {
            problems.add("缺少 rules.transaction.large-amount 配置");
        } else if (transaction.getLargeAmount().getThreshold() <= 0d) {
            problems.add("rules.transaction.large-amount.threshold 必须大于 0");
        }
    }

    /**
     * 校验 CEP 模式配置。
     *
     * @param cep      CEP 配置
     * @param problems 问题列表
     */
    private static void validateCep(RiskEngineConfig.CepConfig cep, List<String> problems) {
        if (cep == null) {
            problems.add("缺少 flink.risk.cep 配置");
            return;
        }
        validateCepPattern("cep.brute-force", cep.getBruteForce(), problems);
        validateCepPattern("cep.credential-stuffing", cep.getCredentialStuffing(), problems);
        RiskEngineConfig.CepPatternConfig hijack = cep.getSessionHijack();
        if (hijack == null || hijack.getWindowMinutes() <= 0) {
            problems.add("cep.session-hijack.window-minutes 必须大于 0");
        }
    }

    /**
     * 校验单个 CEP 模式的窗口与阈值。
     *
     * @param name     配置路径
     * @param pattern  模式配置
     * @param problems 问题列表
     */
    private static void validateCepPattern(String name, RiskEngineConfig.CepPatternConfig pattern,
                                           List<String> problems) {
        if (pattern == null) {
            problems.add("缺少 " + name + " 配置");
            return;
        }
        if (pattern.getWindowMinutes() <= 0) {
            problems.add(name + ".window-minutes 必须大于 0");
        }
        if (pattern.getThreshold() <= 0) {
            problems.add(name + ".threshold 必须大于 0");
        }
    }

    /**
     * 校验特征工程配置。
     *
     * @param features 特征配置
     * @param problems 问题列表
     */
    private static void validateFeatures(RiskEngineConfig.FeaturesConfig features, List<String> problems) {
        if (features == null) {
            problems.add("缺少 flink.risk.features 配置");
            return;
        }
        if (features.getWindows() == null || features.getWindows().isEmpty()) {
            problems.add("features.windows 为空");
        } else {
            for (RiskEngineConfig.WindowConfig window : features.getWindows()) {
                if (window == null || window.getSizeMinutes() <= 0) {
                    problems.add("features.windows 存在非法窗口大小");
                }
            }
        }
        if (features.getUserProfile() == null || features.getUserProfile().isEmpty()) {
            problems.add("features.user-profile 为空");
        }
    }

    /**
     * 校验执行参数。
     *
     * @param execution 执行配置
     * @param problems  问题列表
     */
    private static void validateExecution(RiskEngineConfig.ExecutionConfig execution, List<String> problems) {
        if (execution == null) {
            problems.add("缺少 flink.risk.execution 配置");
            return;
        }
        if (execution.getParallelism() != null && execution.getParallelism().getDefault() <= 0) {
            problems.add("execution.parallelism.default 必须大于 0");
        }
        RiskEngineConfig.CheckpointingConfig checkpointing = execution.getCheckpointing();
        if (checkpointing != null && checkpointing.getIntervalMs() < 0L) {
            problems.add("execution.checkpointing.interval-ms 不能为负数");
        }
    }

    /**
     * 应用并行度配置。
     *
     * @param env               执行环境
     * @param parallelismConfig 并行度配置
     */
    private static void applyParallelism(StreamExecutionEnvironment env,
                                         RiskEngineConfig.ParallelismConfig parallelismConfig) {
        if (parallelismConfig == null) {
            return;
        }
        int parallelism = Math.max(1, parallelismConfig.getDefault());
        env.setParallelism(parallelism);
        if (parallelismConfig.getMax() >= parallelism) {
            env.setMaxParallelism(parallelismConfig.getMax());
        }
    }

    /**
     * 应用检查点配置。
     *
     * @param env                 执行环境
     * @param checkpointingConfig 检查点配置
     */
    private static void applyCheckpointing(StreamExecutionEnvironment env,
                                           RiskEngineConfig.CheckpointingConfig checkpointingConfig) {
        if (checkpointingConfig == null || checkpointingConfig.getIntervalMs() <= 0L) {
            return;
        }
        CheckpointingMode mode = "AT_LEAST_ONCE".equalsIgnoreCase(checkpointingConfig.getMode())
                ? CheckpointingMode.AT_LEAST_ONCE : CheckpointingMode.EXACTLY_ONCE;
        env.enableCheckpointing(checkpointingConfig.getIntervalMs(), mode);
        CheckpointConfig checkpointConfig = env.getCheckpointConfig();
        if (checkpointingConfig.getTimeoutMs() > 0L) {
            checkpointConfig.setCheckpointTimeout(checkpointingConfig.getTimeoutMs());
        }
        if (checkpointingConfig.getMinPauseMs() > 0L) {
            checkpointConfig.setMinPauseBetweenCheckpoints(checkpointingConfig.getMinPauseMs());
        }
        checkpointConfig.setExternalizedCheckpointCleanup(
                CheckpointConfig.ExternalizedCheckpointCleanup.RETAIN_ON_CANCELLATION);
    }

    /**
     * 应用重启策略配置。
     *
     * @param env                  执行环境
     * @param restartStrategyConfig 重启策略配置
     */
    private static void applyRestartStrategy(StreamExecutionEnvironment env,
                                             RiskEngineConfig.RestartStrategyConfig restartStrategyConfig) {
        if (restartStrategyConfig == null) {
            return;
        }
        String type = restartStrategyConfig.getType() == null
                ? "" : restartStrategyConfig.getType().trim().toLowerCase(Locale.ROOT);
        Duration delay = Duration.ofMillis(Math.max(1L, restartStrategyConfig.getDelayMs()));
        Duration maxDelay = Duration.ofMillis(Math.max(delay.toMillis(), restartStrategyConfig.getMaxDelayMs()));
        switch (type) {
            case "none":
                env.setRestartStrategy(RestartStrategies.noRestart());
                break;
            case "fixed-delay":
                env.setRestartStrategy(RestartStrategies.fixedDelayRestart(
                        Math.max(1, restartStrategyConfig.getAttempts()), delay));
                break;
            case "exponential-delay":
            default:
                env.setRestartStrategy(RestartStrategies.exponentialDelayRestart(delay, maxDelay, 1.5d,
                        Duration.ofMillis(Math.max(delay.toMillis(),
                                restartStrategyConfig.getResetBackoffThresholdMs())), 0.1d));
                break;
        }
    }

    /**
     * 判断 Kafka 地址（host:port）能否解析。
     *
     * @param server 地址字符串
     * @return 可解析返回 {@code true}
     */
    private static boolean resolvable(String server) {
        String value = server.contains("://") ? server.substring(server.indexOf("://") + 3) : server;
        int separator = value.lastIndexOf(':');
        if (separator <= 0 || separator == value.length() - 1) {
            return false;
        }
        String host = value.substring(0, separator).trim();
        int port;
        try {
            port = Integer.parseInt(value.substring(separator + 1).trim());
        } catch (NumberFormatException e) {
            return false;
        }
        if (host.isEmpty() || port <= 0 || port > 65535) {
            return false;
        }
        return !new InetSocketAddress(host, port).isUnresolved();
    }
}
