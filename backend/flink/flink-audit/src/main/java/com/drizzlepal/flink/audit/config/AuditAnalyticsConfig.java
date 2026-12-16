package com.drizzlepal.flink.audit.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AuditAnalyticsConfig {

    /** 配置占位符模式，形如 {@code ${KAFKA_BOOTSTRAP:localhost:9092}}。 */
    private static final Pattern PLACEHOLDER =
            Pattern.compile("\\$\\{([A-Za-z0-9_.-]+)(?::([^}]*))?}");

    @JsonProperty("flink")
    private FlinkConfig flink;

    /**
     * 从 YAML 文件加载审计分析作业配置。
     *
     * <p>加载前会把 {@code ${ENV_NAME:default}} 形式的占位符替换为环境变量值（缺失时取默认值），
     * 使同一份 {@code application.yml} 既能本地运行，也能被 DolphinScheduler 以环境变量注入后直接使用。</p>
     *
     * @param path 配置文件路径；相对路径不存在时回退到 {@code src/main/resources/<path>}
     * @return 作业配置
     */
    public static AuditAnalyticsConfig load(String path) {
        try {
            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            File file = new File(path);
            if (!file.exists()) {
                file = new File("src/main/resources/" + path);
            }
            String raw = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            AuditAnalyticsConfig config = mapper.readValue(resolvePlaceholders(raw), AuditAnalyticsConfig.class);
            if (config.flink == null) {
                config.flink = new FlinkConfig();
            }
            return config;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to load config from " + path, e);
        }
    }

    /**
     * 替换配置文本中的 {@code ${NAME:default}} 占位符。
     *
     * @param raw 原始配置文本
     * @return 替换后的配置文本
     */
    public static String resolvePlaceholders(String raw) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        Matcher matcher = PLACEHOLDER.matcher(raw);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String name = matcher.group(1);
            String fallback = matcher.group(2) == null ? "" : matcher.group(2);
            String value = System.getenv(name);
            if (value == null) {
                value = System.getProperty(name);
            }
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(value == null ? fallback : value));
        }
        matcher.appendTail(buffer);
        return buffer.toString();
    }

    public FlinkConfig getFlink() {
        return flink;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        if (flink != null) {
            map.putAll(flink.toMap());
        }
        return map;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FlinkConfig {
        @JsonProperty("audit")
        private AuditConfig audit;

        public AuditConfig getAudit() {
            return audit;
        }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (audit != null) map.put("audit", audit.toMap());
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AuditConfig {
        @JsonProperty("kafka")
        private KafkaConfig kafka;

        @JsonProperty("state")
        private StateConfig state;

        @JsonProperty("windows")
        private List<WindowConfig> windows;

        @JsonProperty("metrics")
        private MetricsConfig metrics;

        @JsonProperty("cep")
        private CepConfig cep;

        @JsonProperty("alerts")
        private AlertsConfig alerts;

        @JsonProperty("sink")
        private SinkConfig sink;

        @JsonProperty("execution")
        private ExecutionConfig execution;

        public KafkaConfig getKafka() { return kafka; }
        public StateConfig getState() { return state; }
        public List<WindowConfig> getWindows() { return windows; }
        public MetricsConfig getMetrics() { return metrics; }
        public CepConfig getCep() { return cep; }
        public AlertsConfig getAlerts() { return alerts; }
        public SinkConfig getSink() { return sink; }
        public ExecutionConfig getExecution() { return execution; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (kafka != null) map.put("kafka", kafka.toMap());
            if (state != null) map.put("state", state.toMap());
            if (windows != null) map.put("windows", windows);
            if (metrics != null) map.put("metrics", metrics.toMap());
            if (cep != null) map.put("cep", cep.toMap());
            if (alerts != null) map.put("alerts", alerts.toMap());
            if (sink != null) map.put("sink", sink.toMap());
            if (execution != null) map.put("execution", execution.toMap());
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KafkaConfig {
        @JsonProperty("bootstrap-servers")
        private String bootstrapServers = "localhost:9092";

        @JsonProperty("consumer-group")
        private String consumerGroup = "flink-audit-analytics";

        @JsonProperty("topics")
        private List<String> topics = List.of(
                "drizzlepal.audit.operation",
                "drizzlepal.audit.auth",
                "drizzlepal.audit.runtime",
                "drizzlepal.risk.events"
        );

        public String getBootstrapServers() { return bootstrapServers; }
        public String getConsumerGroup() { return consumerGroup; }
        public List<String> getTopics() { return topics; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("bootstrap-servers", bootstrapServers);
            map.put("consumer-group", consumerGroup);
            map.put("topics", topics);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StateConfig {
        @JsonProperty("backend")
        private String backend = "rocksdb";

        @JsonProperty("rocksdb")
        private RocksDbConfig rocksdb = new RocksDbConfig();

        @JsonProperty("ttl")
        private TtlConfig ttl = new TtlConfig();

        public String getBackend() { return backend; }
        public RocksDbConfig getRocksdb() { return rocksdb; }
        public TtlConfig getTtl() { return ttl; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("backend", backend);
            if (rocksdb != null) map.put("rocksdb", rocksdb.toMap());
            if (ttl != null) map.put("ttl", ttl.toMap());
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RocksDbConfig {
        @JsonProperty("memory-managed")
        private boolean memoryManaged = true;

        @JsonProperty("write-buffer-size")
        private String writeBufferSize = "128MB";

        public boolean isMemoryManaged() { return memoryManaged; }
        public String getWriteBufferSize() { return writeBufferSize; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("memory-managed", memoryManaged);
            map.put("write-buffer-size", writeBufferSize);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TtlConfig {
        @JsonProperty("session-window")
        private long sessionWindow = 3600000;

        @JsonProperty("user-activity")
        private long userActivity = 86400000;

        @JsonProperty("alert-cache")
        private long alertCache = 3600000;

        public long getSessionWindow() { return sessionWindow; }
        public long getUserActivity() { return userActivity; }
        public long getAlertCache() { return alertCache; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("session-window", sessionWindow);
            map.put("user-activity", userActivity);
            map.put("alert-cache", alertCache);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WindowConfig {
        @JsonProperty("name")
        private String name;

        @JsonProperty("size-seconds")
        private Long sizeSeconds;

        @JsonProperty("size-minutes")
        private Integer sizeMinutes;

        @JsonProperty("size-hours")
        private Integer sizeHours;

        @JsonProperty("slide-seconds")
        private Long slideSeconds;

        @JsonProperty("slide-minutes")
        private Integer slideMinutes;

        @JsonProperty("slide-hours")
        private Integer slideHours;

        public WindowConfig() {}

        public static WindowConfig ofSeconds(String name, long sizeSeconds, long slideSeconds) {
            WindowConfig window = new WindowConfig();
            window.name = name;
            window.sizeSeconds = sizeSeconds;
            window.slideSeconds = slideSeconds;
            return window;
        }

        public WindowConfig(String name, int sizeMinutes, int slideMinutes) {
            this.name = name;
            this.sizeMinutes = sizeMinutes;
            this.slideMinutes = slideMinutes;
        }

        public WindowConfig(String name, int sizeHours, int slideHours, boolean isHours) {
            this.name = name;
            this.sizeHours = sizeHours;
            this.slideHours = slideHours;
        }

        public String getName() { return name; }
        public Long getSizeSeconds() { return sizeSeconds; }
        public Integer getSizeMinutes() { return sizeMinutes; }
        public Integer getSizeHours() { return sizeHours; }
        public Long getSlideSeconds() { return slideSeconds; }
        public Integer getSlideMinutes() { return slideMinutes; }
        public Integer getSlideHours() { return slideHours; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("name", name);
            if (sizeSeconds != null) map.put("size-seconds", sizeSeconds);
            if (sizeMinutes != null) map.put("size-minutes", sizeMinutes);
            if (sizeHours != null) map.put("size-hours", sizeHours);
            if (slideSeconds != null) map.put("slide-seconds", slideSeconds);
            if (slideMinutes != null) map.put("slide-minutes", slideMinutes);
            if (slideHours != null) map.put("slide-hours", slideHours);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetricsConfig {
        @JsonProperty("operation")
        private List<String> operation = List.of(
                "qps_by_module_action", "latency_p50_p95_p99_by_module",
                "error_rate_by_module", "unique_users_by_module", "top_operations_by_count"
        );

        @JsonProperty("auth")
        private List<String> auth = List.of(
                "login_qps", "login_success_rate", "login_fail_by_reason",
                "mfa_trigger_rate", "unique_users_logged_in", "geo_distribution"
        );

        @JsonProperty("runtime")
        private List<String> runtime = List.of(
                "log_level_distribution", "error_spike_detection",
                "exception_top_n", "service_health_score"
        );

        public List<String> getOperation() { return operation; }
        public List<String> getAuth() { return auth; }
        public List<String> getRuntime() { return runtime; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("operation", operation);
            map.put("auth", auth);
            map.put("runtime", runtime);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CepConfig {
        @JsonProperty("error-spike")
        private CepPatternConfig errorSpike = new CepPatternConfig();

        @JsonProperty("login-fail-spike")
        private CepPatternConfig loginFailSpike = new CepPatternConfig();

        @JsonProperty("anomalous-operation")
        private CepPatternConfig anomalousOperation = new CepPatternConfig();

        @JsonProperty("sensitive-operation-anomaly")
        private CepPatternConfig sensitiveOperationAnomaly = new CepPatternConfig();

        public CepPatternConfig getErrorSpike() { return errorSpike; }
        public CepPatternConfig getLoginFailSpike() { return loginFailSpike; }
        public CepPatternConfig getAnomalousOperation() { return anomalousOperation; }
        public CepPatternConfig getSensitiveOperationAnomaly() { return sensitiveOperationAnomaly; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("error-spike", errorSpike != null ? errorSpike.toMap() : null);
            map.put("login-fail-spike", loginFailSpike != null ? loginFailSpike.toMap() : null);
            map.put("anomalous-operation", anomalousOperation != null ? anomalousOperation.toMap() : null);
            map.put("sensitive-operation-anomaly", sensitiveOperationAnomaly != null ? sensitiveOperationAnomaly.toMap() : null);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CepPatternConfig {
        @JsonProperty("pattern")
        private String pattern;

        @JsonProperty("window-minutes")
        private int windowMinutes;

        @JsonProperty("threshold")
        private int threshold;

        @JsonProperty("severity")
        private String severity;

        public String getPattern() { return pattern; }
        public int getWindowMinutes() { return windowMinutes; }
        public int getThreshold() { return threshold; }
        public String getSeverity() { return severity; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("pattern", pattern);
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            map.put("severity", severity);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AlertsConfig {
        @JsonProperty("channels")
        private List<AlertChannelConfig> channels = List.of(
                new AlertChannelConfig("kafka", "drizzlepal.alerts"),
                new AlertChannelConfig("webhook", ""),
                new AlertChannelConfig("email", "")
        );

        @JsonProperty("deduplication")
        private DeduplicationConfig deduplication = new DeduplicationConfig();

        public List<AlertChannelConfig> getChannels() { return channels; }
        public DeduplicationConfig getDeduplication() { return deduplication; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("channels", channels);
            if (deduplication != null) map.put("deduplication", deduplication.toMap());
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AlertChannelConfig {
        @JsonProperty("type")
        private String type;

        @JsonProperty("topic")
        private String topic;

        @JsonProperty("url")
        private String url;

        @JsonProperty("enabled")
        private boolean enabled = true;

        public AlertChannelConfig() {}

        public AlertChannelConfig(String type, String target) {
            this.type = type;
            if ("kafka".equals(type)) this.topic = target;
            else if ("webhook".equals(type)) this.url = target;
        }

        public String getType() { return type; }
        public String getTopic() { return topic; }
        public String getUrl() { return url; }
        public boolean isEnabled() { return enabled; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("type", type);
            if (topic != null) map.put("topic", topic);
            if (url != null) map.put("url", url);
            map.put("enabled", enabled);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeduplicationConfig {
        @JsonProperty("window-minutes")
        private int windowMinutes = 15;

        @JsonProperty("key-by")
        private String keyBy = "alert_type,resource_id";

        public int getWindowMinutes() { return windowMinutes; }
        public String getKeyBy() { return keyBy; }

        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("window-minutes", windowMinutes);
            map.put("key-by", keyBy);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SinkConfig {

        /** MySQL Sink 配置。 */
        @JsonProperty("mysql")
        private MySqlConfig mysql = new MySqlConfig();

        /** Kafka Sink 配置。 */
        @JsonProperty("kafka")
        private KafkaSinkConfig kafka = new KafkaSinkConfig();

        /** Doris Sink 配置。 */
        @JsonProperty("doris")
        private DorisConfig doris = new DorisConfig();

        /**
         * 获取 MySQL Sink 配置。
         * @return mysql
         */
        public MySqlConfig getMysql() {
            return mysql;
        }

        /**
         * 获取 Kafka Sink 配置。
         * @return kafka
         */
        public KafkaSinkConfig getKafka() {
            return kafka;
        }

        /**
         * 获取 Doris Sink 配置。
         * @return doris
         */
        public DorisConfig getDoris() {
            return doris;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (mysql != null) {
                map.put("mysql", mysql.toMap());
            }
            if (kafka != null) {
                map.put("kafka", kafka.toMap());
            }
            if (doris != null) {
                map.put("doris", doris.toMap());
            }
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MySqlConfig {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** JDBC URL。 */
        @JsonProperty("jdbc-url")
        private String jdbcUrl = "jdbc:mysql://localhost:3306/drizzlepal_audit?useSSL=false&serverTimezone=UTC";

        /** 用户名。 */
        @JsonProperty("username")
        private String username = "root";

        /** 密码。 */
        @JsonProperty("password")
        private String password = "root";

        /** 目标表列表。 */
        @JsonProperty("tables")
        private List<String> tables = List.of(
                "audit_metrics_10s", "audit_metrics_1min", "audit_metrics_1hour",
                "audit_alerts", "audit_sessions"
        );

        /**
         * 判断是否启用。
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 JDBC URL。
         * @return jdbcUrl
         */
        public String getJdbcUrl() {
            return jdbcUrl;
        }

        /**
         * 获取用户名。
         * @return username
         */
        public String getUsername() {
            return username;
        }

        /**
         * 获取密码。
         * @return password
         */
        public String getPassword() {
            return password;
        }

        /**
         * 获取目标表列表。
         * @return tables
         */
        public List<String> getTables() {
            return tables;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("jdbc-url", jdbcUrl);
            map.put("username", username);
            map.put("password", password);
            map.put("tables", tables);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KafkaSinkConfig {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** Bootstrap servers 地址。 */
        @JsonProperty("bootstrap-servers")
        private String bootstrapServers = "localhost:9092";

        /** 主题配置。 */
        @JsonProperty("topics")
        private TopicsConfig topics = new TopicsConfig();

        /**
         * 判断是否启用。
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 bootstrap servers 地址。
         * @return bootstrapServers
         */
        public String getBootstrapServers() {
            return bootstrapServers;
        }

        /**
         * 获取主题配置。
         * @return topics
         */
        public TopicsConfig getTopics() {
            return topics;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("bootstrap-servers", bootstrapServers);
            if (topics != null) {
                map.put("topics", topics.toMap());
            }
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TopicsConfig {

        /** 指标主题。 */
        @JsonProperty("metrics")
        private String metrics = "drizzlepal.audit.metrics.realtime";

        /** 告警主题。 */
        @JsonProperty("alerts")
        private String alerts = "drizzlepal.audit.alerts";

        /**
         * 获取指标主题。
         * @return metrics
         */
        public String getMetrics() {
            return metrics;
        }

        /**
         * 获取告警主题。
         * @return alerts
         */
        public String getAlerts() {
            return alerts;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("metrics", metrics);
            map.put("alerts", alerts);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DorisConfig {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = false;

        /** FE 节点地址。 */
        @JsonProperty("fenodes")
        private String fenodes = "localhost:8030";

        /** 数据库名。 */
        @JsonProperty("database")
        private String database = "drizzlepal_audit";

        /**
         * 判断是否启用。
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 FE 节点地址。
         * @return fenodes
         */
        public String getFenodes() {
            return fenodes;
        }

        /**
         * 获取数据库名。
         * @return database
         */
        public String getDatabase() {
            return database;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("fenodes", fenodes);
            map.put("database", database);
            return map;
        }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExecutionConfig {

        /** 检查点配置。 */
        @JsonProperty("checkpointing")
        private CheckpointingConfig checkpointing = new CheckpointingConfig();

        /** 并行度配置。 */
        @JsonProperty("parallelism")
        private ParallelismConfig parallelism = new ParallelismConfig();

        /** 重启策略配置。 */
        @JsonProperty("restart-strategy")
        private RestartStrategyConfig restartStrategy = new RestartStrategyConfig();

        /**
         * 获取检查点配置。
         * @return checkpointing
         */
        public CheckpointingConfig getCheckpointing() {
            return checkpointing;
        }

        /**
         * 获取并行度配置。
         * @return parallelism
         */
        public ParallelismConfig getParallelism() {
            return parallelism;
        }

        /**
         * 获取重启策略配置。
         * @return restartStrategy
         */
        public RestartStrategyConfig getRestartStrategy() {
            return restartStrategy;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (checkpointing != null) {
                map.put("checkpointing", checkpointing.toMap());
            }
            if (parallelism != null) {
                map.put("parallelism", parallelism.toMap());
            }
            if (restartStrategy != null) {
                map.put("restart-strategy", restartStrategy.toMap());
            }
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CheckpointingConfig {

        /** 检查点间隔（毫秒）。 */
        @JsonProperty("interval-ms")
        private long intervalMs = 60000;

        /** 检查点模式（EXACTLY_ONCE / AT_LEAST_ONCE）。 */
        @JsonProperty("mode")
        private String mode = "EXACTLY_ONCE";

        /** 检查点超时（毫秒）。 */
        @JsonProperty("timeout-ms")
        private long timeoutMs = 600000;

        /** 两次检查点之间的最小暂停（毫秒）。 */
        @JsonProperty("min-pause-ms")
        private long minPauseMs = 30000;

        /**
         * 获取检查点间隔（毫秒）。
         * @return intervalMs
         */
        public long getIntervalMs() {
            return intervalMs;
        }

        /**
         * 获取检查点模式。
         * @return mode
         */
        public String getMode() {
            return mode;
        }

        /**
         * 获取检查点超时（毫秒）。
         * @return timeoutMs
         */
        public long getTimeoutMs() {
            return timeoutMs;
        }

        /**
         * 获取最小暂停间隔（毫秒）。
         * @return minPauseMs
         */
        public long getMinPauseMs() {
            return minPauseMs;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("interval-ms", intervalMs);
            map.put("mode", mode);
            map.put("timeout-ms", timeoutMs);
            map.put("min-pause-ms", minPauseMs);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ParallelismConfig {

        /** 默认并行度。 */
        @JsonProperty("default")
        private int defaultParallelism = 4;

        /** 最大并行度。 */
        @JsonProperty("max")
        private int maxParallelism = 16;

        /**
         * 获取默认并行度。
         * @return defaultParallelism
         */
        public int getDefault() {
            return defaultParallelism;
        }

        /**
         * 获取最大并行度。
         * @return maxParallelism
         */
        public int getMax() {
            return maxParallelism;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("default", defaultParallelism);
            map.put("max", maxParallelism);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RestartStrategyConfig {

        /** 重启策略类型（exponential-delay / fixed-delay / failure-rate）。 */
        @JsonProperty("type")
        private String type = "exponential-delay";

        /** 最大重启尝试次数。 */
        @JsonProperty("attempts")
        private int attempts = 10;

        /** 初始延迟（毫秒）。 */
        @JsonProperty("delay-ms")
        private long delayMs = 30000;

        /** 最大延迟（毫秒）。 */
        @JsonProperty("max-delay-ms")
        private long maxDelayMs = 600000;

        /** 退避重置阈值（毫秒）。 */
        @JsonProperty("reset-backoff-threshold-ms")
        private long resetBackoffThresholdMs = 3600000;

        /**
         * 获取重启策略类型。
         * @return type
         */
        public String getType() {
            return type;
        }

        /**
         * 获取最大重启尝试次数。
         * @return attempts
         */
        public int getAttempts() {
            return attempts;
        }

        /**
         * 获取初始延迟（毫秒）。
         * @return delayMs
         */
        public long getDelayMs() {
            return delayMs;
        }

        /**
         * 获取最大延迟（毫秒）。
         * @return maxDelayMs
         */
        public long getMaxDelayMs() {
            return maxDelayMs;
        }

        /**
         * 获取退避重置阈值（毫秒）。
         * @return resetBackoffThresholdMs
         */
        public long getResetBackoffThresholdMs() {
            return resetBackoffThresholdMs;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("type", type);
            map.put("attempts", attempts);
            map.put("delay-ms", delayMs);
            map.put("max-delay-ms", maxDelayMs);
            map.put("reset-backoff-threshold-ms", resetBackoffThresholdMs);
            return map;
        }
    }
}