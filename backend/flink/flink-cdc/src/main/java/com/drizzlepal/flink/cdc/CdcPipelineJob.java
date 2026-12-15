package com.drizzlepal.flink.cdc;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.drizzlepal.flink.cdc.sink.ClickHouseSinkFactory;
import com.drizzlepal.flink.cdc.sink.DorisSinkFactory;
import com.drizzlepal.flink.cdc.sink.KafkaSinkFactory;
import com.drizzlepal.flink.cdc.sink.MySqlSinkFactory;
import com.drizzlepal.flink.cdc.source.PostgresCdcSourceFactory;
import com.drizzlepal.flink.cdc.transform.SchemaEvolutionHandler;
import com.drizzlepal.flink.cdc.transform.TableJoinEnrichment;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Flink CDC 管道作业入口。
 *
 * <p>
 * 运行模式：
 * </p>
 * <ul>
 * <li>{@code continuous}：作业本身就是常驻流式管道（PostgreSQL 全量 + 增量 → 归一化 → 维表增强 → 多端 Sink），不自行调度、
 * 不内置定时器，扩缩容与重启由 DolphinScheduler / Flink 集群负责。</li>
 * <li>{@code once}：仅在 {@code startup.mode=snapshot}（纯全量）时源会自然结束，可直接跑；其余情况 CDC 源是无界流， 无法自行收敛，记录告警后回落到
 * {@code continuous}。</li>
 * <li>{@code health-check}：只校验配置与各 Sink 的可配置性并输出摘要，不提交任何作业。</li>
 * </ul>
 */
public final class CdcPipelineJob {

    /** 作业名称。 */
    public static final String JOB_NAME = "drizzlepal-flink-cdc-pipeline";

    /** 默认配置文件。 */
    public static final String DEFAULT_CONFIG_PATH = "application.yml";

    /** 常驻流式模式。 */
    public static final String MODE_CONTINUOUS = "continuous";

    /** 一次性模式。 */
    public static final String MODE_ONCE = "once";

    /** 健康检查模式。 */
    public static final String MODE_HEALTH_CHECK = "health-check";

    /** 纯全量启动模式，用于判断 once 模式是否可自然结束。 */
    private static final String STARTUP_SNAPSHOT_ONLY = "snapshot";

    /** 日志工具。 */
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(CdcPipelineJob.class);

    /** 工具类禁止实例化。 */
    private CdcPipelineJob() {
    }

    /**
     * 作业入口。
     *
     * @param args
     *        命令行参数：{@code --config <path>}、{@code --mode continuous|once|health-check}
     */
    public static void main(String[] args) {
        String configPath = argValue(args, "--config", DEFAULT_CONFIG_PATH);
        String mode = argValue(args, "--mode", MODE_CONTINUOUS);
        CdcPipelineConfig config = CdcPipelineConfig.load(configPath);
        LOG.info("加载 CDC 管道配置：path={}, mode={}, tables={}", configPath, mode,
                config.getFlink() == null ? 0 : config.getFlink().getTables().size());
        if (MODE_HEALTH_CHECK.equalsIgnoreCase(mode)) {
            healthCheck(config);
            return;
        }
        if (MODE_ONCE.equalsIgnoreCase(mode)) {
            if (!isSnapshotOnly(config)) {
                LOG.warn("once 模式：CDC 源是无界流（startup.mode 不是 snapshot），无法自行结束，已回落到 continuous 模式；"
                        + "如需一次性全量同步，请把 postgres.startup.mode 设为 snapshot 后重试");
            } else {
                LOG.info("once 模式：startup.mode=snapshot，源在全量快照读取完成后自然结束");
            }
        } else if (!MODE_CONTINUOUS.equalsIgnoreCase(mode)) {
            throw new IllegalArgumentException("不支持的运行模式：" + mode + "（可选 continuous / once / health-check）");
        }
        org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env =
                org.apache.flink.streaming.api.environment.StreamExecutionEnvironment.getExecutionEnvironment();
        configureExecutionEnvironment(env, config);
        buildPipeline(env, config);
        try {
            env.execute(JOB_NAME);
        } catch (Exception e) {
            throw new IllegalStateException("CDC 管道执行失败：" + JOB_NAME, e);
        }
    }

    /**
     * 读取命令行参数值。
     *
     * @param args
     *        命令行参数
     * @param name
     *        参数名（含前缀，如 {@code --config}）
     * @param defaultValue
     *        缺省值
     * @return 参数值或缺省值
     */
    public static String argValue(String[] args, String name, String defaultValue) {
        if (args == null) {
            return defaultValue;
        }
        String prefix = name + "=";
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (arg == null) {
                continue;
            }
            if (arg.equals(name) && i + 1 < args.length) {
                return args[i + 1];
            }
            if (arg.startsWith(prefix)) {
                return arg.substring(prefix.length());
            }
        }
        return defaultValue;
    }

    /**
     * 校验配置与各 Sink 的可配置性，输出摘要；不提交任何作业。
     *
     * @param config
     *        管道配置
     * @throws IllegalStateException
     *         配置不合法时抛出（供 DolphinScheduler 健康检查判定失败）
     */
    public static void healthCheck(CdcPipelineConfig config) {
        List<String> problems = new ArrayList<>();
        if (config == null || config.getFlink() == null) {
            throw new IllegalStateException("健康检查失败：缺少 flink 配置节点");
        }
        validateSource(config, problems);
        List<String> enabledSinks = new ArrayList<>();
        validateSinks(config.getFlink().getSink(), enabledSinks, problems);
        if (enabledSinks.isEmpty()) {
            problems.add("未启用任何 Sink（flink.sink.*.enabled 全为 false）");
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("健康检查失败：" + String.join("；", problems));
        }
        CdcPipelineConfig.PostgresConfig postgres = config.getFlink().getCdc().getPostgres();
        LOG.info("健康检查通过：postgres={}:{}/{}, slot={}, startup={}, parallelism={}, tables={}, sinks={}",
                postgres.getHostname(), postgres.getPort(), postgres.getDatabaseName(), postgres.getSlotName(),
                postgres.getStartup() == null ? "initial" : postgres.getStartup().getMode(),
                postgres.getScan() == null ? 1 : postgres.getScan().getParallelism(),
                config.getFlink().getTables().size(), enabledSinks);
    }

    /**
     * 配置执行环境：并行度、检查点、重启策略、状态后端。
     *
     * @param env
     *        Flink 执行环境
     * @param config
     *        管道配置
     */
    public static void configureExecutionEnvironment(
            org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env, CdcPipelineConfig config) {
        CdcPipelineConfig.ExecutionConfig execution = config.getFlink() == null
                ? null : config.getFlink().getExecution();
        if (execution == null) {
            return;
        }
        if (execution.getParallelism() != null) {
            env.setParallelism(Math.max(1, execution.getParallelism().getDefault()));
            env.setMaxParallelism(Math.max(1, execution.getParallelism().getMax()));
        }
        applyCheckpointing(env, execution.getCheckpointing());
        applyRestartStrategy(env, execution.getRestartStrategy());
        applyStateBackend(env, execution.getState());
    }

    /**
     * 构建管道拓扑：CDC 源 → Schema 演进 → 维表增强 → 各启用的 Sink。
     *
     * @param env
     *        Flink 执行环境
     * @param config
     *        管道配置
     */
    public static void buildPipeline(org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env,
            CdcPipelineConfig config) {
        org.apache.flink.streaming.api.datastream.DataStreamSource<String> source =
                PostgresCdcSourceFactory.create(env, config);
        org.apache.flink.streaming.api.datastream.DataStream<CdcRecord> records = source
                .process(new SchemaEvolutionHandler())
                .name("schema-evolution")
                .setParallelism(Math.max(1, config.getFlink().getCdc().getPostgres().getScan().getParallelism()));
        org.apache.flink.streaming.api.datastream.DataStream<CdcRecord> enriched = records
                .process(TableJoinEnrichment.fromConfig(config))
                .name("table-join-enrichment");
        attachSinks(enriched, config.getFlink().getSink());
    }

    /** 追加各启用的 Sink。 */
    private static void attachSinks(org.apache.flink.streaming.api.datastream.DataStream<CdcRecord> stream,
            CdcPipelineConfig.SinkConfig sinks) {
        if (sinks == null) {
            throw new IllegalArgumentException("缺少 flink.sink 配置");
        }
        int attached = 0;
        if (sinks.getMysql() != null && sinks.getMysql().isEnabled()) {
            stream.addSink(MySqlSinkFactory.create(sinks.getMysql()))
                    .name(MySqlSinkFactory.SINK_NAME)
                    .setParallelism(MySqlSinkFactory.parallelism(sinks.getMysql()));
            attached++;
        }
        if (sinks.getDoris() != null && sinks.getDoris().isEnabled()) {
            stream.addSink(DorisSinkFactory.create(sinks.getDoris()))
                    .name(DorisSinkFactory.SINK_NAME);
            attached++;
        }
        if (sinks.getClickhouse() != null && sinks.getClickhouse().isEnabled()) {
            stream.addSink(ClickHouseSinkFactory.create(sinks.getClickhouse()))
                    .name(ClickHouseSinkFactory.SINK_NAME);
            attached++;
        }
        if (sinks.getKafka() != null && sinks.getKafka().isEnabled()) {
            stream.sinkTo(KafkaSinkFactory.create(sinks.getKafka()))
                    .name(KafkaSinkFactory.SINK_NAME);
            attached++;
        }
        if (attached == 0) {
            throw new IllegalArgumentException("未启用任何 Sink（flink.sink.*.enabled 全为 false）");
        }
        LOG.info("Sink 挂载完成：count={}", attached);
    }

    /** 校验源配置。 */
    private static void validateSource(CdcPipelineConfig config, List<String> problems) {
        if (config.getFlink().getCdc() == null || config.getFlink().getCdc().getPostgres() == null) {
            problems.add("缺少 flink.cdc.postgres 配置");
            return;
        }
        CdcPipelineConfig.PostgresConfig postgres = config.getFlink().getCdc().getPostgres();
        if (postgres.getHostname() == null || postgres.getHostname().isBlank()) {
            problems.add("postgres.hostname 为空");
        }
        if (postgres.getDatabaseName() == null || postgres.getDatabaseName().isBlank()) {
            problems.add("postgres.database-name 为空");
        }
        if (postgres.getSlotName() == null || postgres.getSlotName().isBlank()) {
            problems.add("postgres.slot-name 为空");
        }
        if (postgres.getDecodingPluginName() == null || postgres.getDecodingPluginName().isBlank()) {
            problems.add("postgres.decoding-plugin-name 为空");
        }
        try {
            PostgresCdcSourceFactory.startupOptions(postgres);
        } catch (RuntimeException e) {
            problems.add(e.getMessage());
        }
        try {
            PostgresCdcSourceFactory.tableNames(config);
        } catch (RuntimeException e) {
            problems.add(e.getMessage());
        }
    }

    /** 校验各 Sink 的可配置性，收集已启用的 Sink。 */
    private static void validateSinks(CdcPipelineConfig.SinkConfig sinks, List<String> enabled, List<String> problems) {
        if (sinks == null) {
            problems.add("缺少 flink.sink 配置");
            return;
        }
        if (sinks.getMysql() != null && sinks.getMysql().isEnabled()) {
            String url = sinks.getMysql().getJdbcUrl();
            if (url == null || !url.startsWith("jdbc:mysql://")) {
                problems.add("mysql.jdbc-url 必须以 jdbc:mysql:// 开头");
            } else {
                enabled.add("mysql");
            }
        }
        if (sinks.getDoris() != null && sinks.getDoris().isEnabled()) {
            if (sinks.getDoris().getFenodes() == null || sinks.getDoris().getFenodes().isBlank()) {
                problems.add("doris.fenodes 为空");
            } else if (sinks.getDoris().getDatabase() == null || sinks.getDoris().getDatabase().isBlank()) {
                problems.add("doris.database 为空");
            } else {
                enabled.add("doris(" + DorisSinkFactory.jdbcUrl(sinks.getDoris()) + ")");
            }
        }
        if (sinks.getClickhouse() != null && sinks.getClickhouse().isEnabled()) {
            String url = sinks.getClickhouse().getJdbcUrl();
            if (url == null || !url.startsWith("jdbc:clickhouse://")) {
                problems.add("clickhouse.jdbc-url 必须以 jdbc:clickhouse:// 开头");
            } else {
                enabled.add("clickhouse");
            }
        }
        if (sinks.getKafka() != null && sinks.getKafka().isEnabled()) {
            if (sinks.getKafka().getBootstrapServers() == null || sinks.getKafka().getBootstrapServers().isBlank()) {
                problems.add("kafka.bootstrap-servers 为空");
            } else if (sinks.getKafka().getTopicPrefix() == null || sinks.getKafka().getTopicPrefix().isBlank()) {
                problems.add("kafka.topic-prefix 为空");
            } else {
                String guarantee = sinks.getKafka().getSink() == null
                        ? "at-least-once" : sinks.getKafka().getSink().getDeliveryGuarantee();
                KafkaSinkFactory.deliveryGuarantee(guarantee);
                enabled.add("kafka");
            }
        }
    }

    /** 应用检查点配置。 */
    private static void applyCheckpointing(
            org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env,
            CdcPipelineConfig.CheckpointingConfig checkpointing) {
        if (checkpointing == null) {
            return;
        }
        org.apache.flink.streaming.api.CheckpointingMode mode = "AT_LEAST_ONCE"
                .equalsIgnoreCase(checkpointing.getMode())
                        ? org.apache.flink.streaming.api.CheckpointingMode.AT_LEAST_ONCE
                        : org.apache.flink.streaming.api.CheckpointingMode.EXACTLY_ONCE;
        env.enableCheckpointing(checkpointing.getIntervalMs(), mode);
        org.apache.flink.streaming.api.environment.CheckpointConfig config = env.getCheckpointConfig();
        config.setCheckpointTimeout(checkpointing.getTimeoutMs());
        config.setMinPauseBetweenCheckpoints(checkpointing.getMinPauseMs());
        config.setMaxConcurrentCheckpoints(checkpointing.getMaxConcurrentCheckpoints());
        config.enableExternalizedCheckpoints(externalizedCleanup(checkpointing.getExternalizedCheckpointCleanup()));
    }

    /** 解析外部化检查点清理策略。 */
    private static org.apache.flink.streaming.api.environment.CheckpointConfig.ExternalizedCheckpointCleanup
            externalizedCleanup(String value) {
        if (value == null || value.isBlank() || "RETAIN_ON_CANCELLATION".equalsIgnoreCase(value)) {
            return org.apache.flink.streaming.api.environment.CheckpointConfig.ExternalizedCheckpointCleanup
                    .RETAIN_ON_CANCELLATION;
        }
        if ("DELETE_ON_CANCELLATION".equalsIgnoreCase(value)) {
            return org.apache.flink.streaming.api.environment.CheckpointConfig.ExternalizedCheckpointCleanup
                    .DELETE_ON_CANCELLATION;
        }
        return org.apache.flink.streaming.api.environment.CheckpointConfig.ExternalizedCheckpointCleanup.NO_EXTERNALIZED_CHECKPOINTS;
    }

    /** 应用重启策略。 */
    private static void applyRestartStrategy(
            org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env,
            CdcPipelineConfig.RestartStrategyConfig restart) {
        if (restart == null) {
            return;
        }
        String type = restart.getType() == null ? "" : restart.getType().trim().toLowerCase();
        if ("fixed-delay".equals(type)) {
            env.setRestartStrategy(org.apache.flink.api.common.restartstrategy.RestartStrategies
                    .fixedDelayRestart(restart.getAttempts(), Duration.ofMillis(restart.getDelayMs())));
            return;
        }
        if ("failure-rate".equals(type)) {
            env.setRestartStrategy(org.apache.flink.api.common.restartstrategy.RestartStrategies.failureRateRestart(
                    restart.getMaxFailuresPerInterval(), Duration.ofMillis(restart.getFailureRateIntervalMs()),
                    Duration.ofMillis(restart.getDelayMs())));
            return;
        }
        env.setRestartStrategy(org.apache.flink.api.common.restartstrategy.RestartStrategies.exponentialDelayRestart(
                Duration.ofMillis(restart.getDelayMs()), Duration.ofMillis(restart.getMaxDelayMs()), 1.5D,
                Duration.ofMillis(restart.getResetBackoffThresholdMs()), 1.0D));
    }

    /** 应用状态后端。 */
    private static void applyStateBackend(
            org.apache.flink.streaming.api.environment.StreamExecutionEnvironment env,
            CdcPipelineConfig.StateConfig state) {
        if (state == null || state.getBackend() == null) {
            return;
        }
        if ("rocksdb".equalsIgnoreCase(state.getBackend().trim())) {
            env.setStateBackend(new org.apache.flink.contrib.streaming.state.EmbeddedRocksDBStateBackend(true));
            LOG.info("状态后端：RocksDB（memory-managed）");
        }
    }

    /** 源是否为纯全量（snapshot only）。 */
    private static boolean isSnapshotOnly(CdcPipelineConfig config) {
        if (config.getFlink() == null || config.getFlink().getCdc() == null
                || config.getFlink().getCdc().getPostgres() == null) {
            return false;
        }
        CdcPipelineConfig.PostgresConfig postgres = config.getFlink().getCdc().getPostgres();
        return postgres.getStartup() != null && postgres.getStartup().getMode() != null
                && STARTUP_SNAPSHOT_ONLY.equalsIgnoreCase(postgres.getStartup().getMode().trim());
    }
}
