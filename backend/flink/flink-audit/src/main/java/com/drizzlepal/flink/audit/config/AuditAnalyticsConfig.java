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

/**
 * 审计流分析作业配置根类，支持从 YAML 文件加载并解析占位符。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AuditAnalyticsConfig {

    /** 配置占位符模式，形如 {@code ${KAFKA_BOOTSTRAP:localhost:9092}}。 */
    private static final Pattern PLACEHOLDER =
            Pattern.compile("\\$\\{([A-Za-z0-9_.-]+)(?::([^}]*))?}");

    /** Flink 运行时配置。 */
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

    /**
     * 获取 Flink 运行时配置。
     *
     * @return flink
     */
    public FlinkConfig getFlink() {
        return flink;
    }

    /**
     * 转为 Map，用于 Flink 全局参数传递。
     *
     * @return 配置 Map
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        if (flink != null) {
            map.putAll(flink.toMap());
        }
        return map;
    }

    /**
     * Flink 运行时配置容器。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FlinkConfig {

        /** 审计业务配置。 */
        @JsonProperty("audit")
        private AuditConfig audit;

        /**
         * 获取审计业务配置。
         *
         * @return audit
         */
        public AuditConfig getAudit() {
            return audit;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (audit != null) {
                map.put("audit", audit.toMap());
            }
            return map;
        }
    }

    /**
     * 审计业务核心配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AuditConfig {

        /** Kafka 源/汇配置。 */
        @JsonProperty("kafka")
        private KafkaConfig kafka;

        /** 状态后端配置。 */
        @JsonProperty("state")
        private StateConfig state;

        /** 窗口配置列表。 */
        @JsonProperty("windows")
        private List<WindowConfig> windows;

        /** 指标配置。 */
        @JsonProperty("metrics")
        private MetricsConfig metrics;

        /** CEP 模式配置。 */
        @JsonProperty("cep")
        private CepConfig cep;

        /** 告警配置。 */
        @JsonProperty("alerts")
        private AlertsConfig alerts;

        /** Sink 配置。 */
        @JsonProperty("sink")
        private SinkConfig sink;

        /** 执行环境配置。 */
        @JsonProperty("execution")
        private ExecutionConfig execution;

        /**
         * 获取 Kafka 配置。
         *
         * @return kafka
         */
        public KafkaConfig getKafka() {
            return kafka;
        }

        /**
         * 获取状态后端配置。
         *
         * @return state
         */
        public StateConfig getState() {
            return state;
        }

        /**
         * 获取窗口配置列表。
         *
         * @return windows
         */
        public List<WindowConfig> getWindows() {
            return windows;
        }

        /**
         * 获取指标配置。
         *
         * @return metrics
         */
        public MetricsConfig getMetrics() {
            return metrics;
        }

        /**
         * 获取 CEP 配置。
         *
         * @return cep
         */
        public CepConfig getCep() {
            return cep;
        }

        /**
         * 获取告警配置。
         *
         * @return alerts
         */
        public AlertsConfig getAlerts() {
            return alerts;
        }

        /**
         * 获取 Sink 配置。
         *
         * @return sink
         */
        public SinkConfig getSink() {
            return sink;
        }

        /**
         * 获取执行环境配置。
         *
         * @return execution
         */
        public ExecutionConfig getExecution() {
            return execution;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (kafka != null) {
                map.put("kafka", kafka.toMap());
            }
            if (state != null) {
                map.put("state", state.toMap());
            }
            if (windows != null) {
                map.put("windows", windows);
            }
            if (metrics != null) {
                map.put("metrics", metrics.toMap());
            }
            if (cep != null) {
                map.put("cep", cep.toMap());
            }
            if (alerts != null) {
                map.put("alerts", alerts.toMap());
            }
            if (sink != null) {
                map.put("sink", sink.toMap());
            }
            if (execution != null) {
                map.put("execution", execution.toMap());
            }
            return map;
        }
    }

    /**
     * Kafka 消费/生产配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KafkaConfig {

        /** Bootstrap servers 地址。 */
        @JsonProperty("bootstrap-servers")
        private String bootstrapServers = "localhost:9092";

        /** 消费者组 ID。 */
        @JsonProperty("consumer-group")
        private String consumerGroup = "flink-audit-analytics";

        /** 订阅的主题列表。 */
        @JsonProperty("topics")
        private List<String> topics = List.of(
                "drizzlepal.audit.operation",
                "drizzlepal.audit.auth",
                "drizzlepal.audit.runtime",
                "drizzlepal.risk.events"
        );

        /**
         * 获取 bootstrap servers 地址。
         *
         * @return bootstrapServers
         */
        public String getBootstrapServers() {
            return bootstrapServers;
        }

        /**
         * 获取消费者组 ID。
         *
         * @return consumerGroup
         */
        public String getConsumerGroup() {
            return consumerGroup;
        }

        /**
         * 获取订阅的主题列表。
         *
         * @return topics
         */
        public List<String> getTopics() {
            return topics;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("bootstrap-servers", bootstrapServers);
            map.put("consumer-group", consumerGroup);
            map.put("topics", topics);
            return map;
        }
    }

    /**
     * 状态后端配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StateConfig {

        /** 后端类型（rocksdb / hashmap）。 */
        @JsonProperty("backend")
        private String backend = "rocksdb";

        /** RocksDB 细节配置。 */
        @JsonProperty("rocksdb")
        private RocksDbConfig rocksdb = new RocksDbConfig();

        /** TTL 配置。 */
        @JsonProperty("ttl")
        private TtlConfig ttl = new TtlConfig();

        /**
         * 获取后端类型。
         *
         * @return backend
         */
        public String getBackend() {
            return backend;
        }

        /**
         * 获取 RocksDB 配置。
         *
         * @return rocksdb
         */
        public RocksDbConfig getRocksdb() {
            return rocksdb;
        }

        /**
         * 获取 TTL 配置。
         *
         * @return ttl
         */
        public TtlConfig getTtl() {
            return ttl;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("backend", backend);
            if (rocksdb != null) {
                map.put("rocksdb", rocksdb.toMap());
            }
            if (ttl != null) {
                map.put("ttl", ttl.toMap());
            }
            return map;
        }
    }

    /**
     * RocksDB 状态后端细节配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RocksDbConfig {

        /** 是否使用托管内存。 */
        @JsonProperty("memory-managed")
        private boolean memoryManaged = true;

        /** 写缓冲区大小。 */
        @JsonProperty("write-buffer-size")
        private String writeBufferSize = "128MB";

        /** 压缩级别最大尺寸基准。 */
        @JsonProperty("compaction-level-max-size-level-base")
        private String compactionLevelMaxSizeLevelBase = "160MB";

        /**
         * 判断是否使用托管内存。
         *
         * @return memoryManaged
         */
        public boolean isMemoryManaged() {
            return memoryManaged;
        }

        /**
         * 获取写缓冲区大小。
         *
         * @return writeBufferSize
         */
        public String getWriteBufferSize() {
            return writeBufferSize;
        }

        /**
         * 获取压缩级别最大尺寸基准。
         *
         * @return compactionLevelMaxSizeLevelBase
         */
        public String getCompactionLevelMaxSizeLevelBase() {
            return compactionLevelMaxSizeLevelBase;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("memory-managed", memoryManaged);
            map.put("write-buffer-size", writeBufferSize);
            map.put("compaction-level-max-size-level-base", compactionLevelMaxSizeLevelBase);
            return map;
        }
    }

    /**
     * 状态 TTL 配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TtlConfig {

        /** 会话窗口 TTL（毫秒）。 */
        @JsonProperty("session-window")
        private long sessionWindow = 3600000;

        /** 用户活动 TTL（毫秒）。 */
        @JsonProperty("user-activity")
        private long userActivity = 86400000;

        /** 告警缓存 TTL（毫秒）。 */
        @JsonProperty("alert-cache")
        private long alertCache = 3600000;

        /**
         * 获取会话窗口 TTL（毫秒）。
         *
         * @return sessionWindow
         */
        public long getSessionWindow() {
            return sessionWindow;
        }

        /**
         * 获取用户活动 TTL（毫秒）。
         *
         * @return userActivity
         */
        public long getUserActivity() {
            return userActivity;
        }

        /**
         * 获取告警缓存 TTL（毫秒）。
         *
         * @return alertCache
         */
        public long getAlertCache() {
            return alertCache;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("session-window", sessionWindow);
            map.put("user-activity", userActivity);
            map.put("alert-cache", alertCache);
            return map;
        }
    }

    /**
     * 窗口配置（支持秒/分钟/小时，互斥）。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WindowConfig {

        /** 窗口名称。 */
        @JsonProperty("name")
        private String name;

        /** 窗口大小（秒）。 */
        @JsonProperty("size-seconds")
        private Long sizeSeconds;

        /** 窗口大小（分钟）。 */
        @JsonProperty("size-minutes")
        private Integer sizeMinutes;

        /** 窗口大小（小时）。 */
        @JsonProperty("size-hours")
        private Integer sizeHours;

        /** 滑动步长（秒）。 */
        @JsonProperty("slide-seconds")
        private Long slideSeconds;

        /** 滑动步长（分钟）。 */
        @JsonProperty("slide-minutes")
        private Integer slideMinutes;

        /** 滑动步长（小时）。 */
        @JsonProperty("slide-hours")
        private Integer slideHours;

        /** 无参构造器（Jackson 反序列化需要）。 */
        public WindowConfig() {
        }

        /**
         * 构造函数（秒）。
         *
         * @param name         窗口名称
         * @param sizeSeconds  窗口大小（秒）
         * @param slideSeconds 滑动步长（秒）
         */
        public WindowConfig(String name, int sizeSeconds, int slideSeconds) {
            this.name = name;
            this.sizeSeconds = (long) sizeSeconds;
            this.slideSeconds = (long) slideSeconds;
        }

        /**
         * 构造函数（小时）。
         *
         * @param name         窗口名称
         * @param sizeHours    窗口大小（小时）
         * @param slideHours   滑动步长（小时）
         * @param isHours      标记为小时模式（忽略，仅用于重载区分）
         */
        public WindowConfig(String name, int sizeHours, int slideHours, boolean isHours) {
            this.name = name;
            this.sizeHours = sizeHours;
            this.slideHours = slideHours;
        }

        /**
         * 获取窗口名称。
         *
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * 获取窗口大小（秒）。
         *
         * @return sizeSeconds
         */
        public Long getSizeSeconds() {
            return sizeSeconds;
        }

        /**
         * 获取窗口大小（分钟）。
         *
         * @return sizeMinutes
         */
        public Integer getSizeMinutes() {
            return sizeMinutes;
        }

        /**
         * 获取窗口大小（小时）。
         *
         * @return sizeHours
         */
        public Integer getSizeHours() {
            return sizeHours;
        }

        /**
         * 获取滑动步长（秒）。
         *
         * @return slideSeconds
         */
        public Long getSlideSeconds() {
            return slideSeconds;
        }

        /**
         * 获取滑动步长（分钟）。
         *
         * @return slideMinutes
         */
        public Integer getSlideMinutes() {
            return slideMinutes;
        }

        /**
         * 获取滑动步长（小时）。
         *
         * @return slideHours
         */
        public Integer getSlideHours() {
            return slideHours;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("name", name);
            if (sizeSeconds != null) {
                map.put("size-seconds", sizeSeconds);
            }
            if (sizeMinutes != null) {
                map.put("size-minutes", sizeMinutes);
            }
            if (sizeHours != null) {
                map.put("size-hours", sizeHours);
            }
            if (slideSeconds != null) {
                map.put("slide-seconds", slideSeconds);
            }
            if (slideMinutes != null) {
                map.put("slide-minutes", slideMinutes);
            }
            if (slideHours != null) {
                map.put("slide-hours", slideHours);
            }
            return map;
        }
    }

    /**
     * 指标配置：各类别需要聚合的指标列表。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MetricsConfig {

        /** 操作审计指标列表。 */
        @JsonProperty("operation")
        private List<String> operation = List.of(
                "qps_by_module_action", "latency_p50_p95_p99_by_module",
                "error_rate_by_module", "unique_users_by_module", "top_operations_by_count"
        );

        /** 认证审计指标列表。 */
        @JsonProperty("auth")
        private List<String> auth = List.of(
                "login_qps", "login_success_rate", "login_fail_by_reason",
                "mfa_trigger_rate", "unique_users_logged_in", "geo_distribution"
        );

        /** 运行日志指标列表。 */
        @JsonProperty("runtime")
        private List<String> runtime = List.of(
                "log_level_distribution", "error_spike_detection",
                "exception_top_n", "service_health_score"
        );

        /**
         * 获取操作审计指标列表。
         *
         * @return operation
         */
        public List<String> getOperation() {
            return operation;
        }

        /**
         * 获取认证审计指标列表。
         *
         * @return auth
         */
        public List<String> getAuth() {
            return auth;
        }

        /**
         * 获取运行日志指标列表。
         *
         * @return runtime
         */
        public List<String> getRuntime() {
            return runtime;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("operation", operation);
            map.put("auth", auth);
            map.put("runtime", runtime);
            return map;
        }
    }

    /**
     * CEP 告警规则配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CepConfig {

        /** 错误率突增检测配置。 */
        @JsonProperty("error-spike")
        private CepPatternConfig errorSpike = new CepPatternConfig();

        /** 登录失败突增检测配置。 */
        @JsonProperty("login-fail-spike")
        private CepPatternConfig loginFailSpike = new CepPatternConfig();

        /** 异常操作模式检测配置。 */
        @JsonProperty("anomalous-operation")
        private CepPatternConfig anomalousOperation = new CepPatternConfig();

        /** 敏感操作异常检测配置。 */
        @JsonProperty("sensitive-operation-anomaly")
        private CepPatternConfig sensitiveOperationAnomaly = new CepPatternConfig();

        /**
         * 获取错误率突增检测配置。
         *
         * @return errorSpike
         */
        public CepPatternConfig getErrorSpike() {
            return errorSpike;
        }

        /**
         * 获取登录失败突增检测配置。
         *
         * @return loginFailSpike
         */
        public CepPatternConfig getLoginFailSpike() {
            return loginFailSpike;
        }

        /**
         * 获取异常操作模式检测配置。
         *
         * @return anomalousOperation
         */
        public CepPatternConfig getAnomalousOperation() {
            return anomalousOperation;
        }

        /**
         * 获取敏感操作异常检测配置。
         *
         * @return sensitiveOperationAnomaly
         */
        public CepPatternConfig getSensitiveOperationAnomaly() {
            return sensitiveOperationAnomaly;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("error-spike", errorSpike != null ? errorSpike.toMap() : null);
            map.put("login-fail-spike", loginFailSpike != null ? loginFailSpike.toMap() : null);
            map.put("anomalous-operation", anomalousOperation != null ? anomalousOperation.toMap() : null);
            map.put("sensitive-operation-anomaly", sensitiveOperationAnomaly != null ? sensitiveOperationAnomaly.toMap() : null);
            return map;
        }
    }

    /**
     * CEP 单个模式配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CepPatternConfig {

        /** CEP 模式字符串。 */
        @JsonProperty("pattern")
        private String pattern;

        /** 时间窗口（分钟）。 */
        @JsonProperty("window-minutes")
        private int windowMinutes;

        /** 触发阈值。 */
        @JsonProperty("threshold")
        private int threshold;

        /** 告警严重级别。 */
        @JsonProperty("severity")
        private String severity;

        /**
         * 获取 CEP 模式字符串。
         *
         * @return pattern
         */
        public String getPattern() {
            return pattern;
        }

        /**
         * 获取时间窗口（分钟）。
         *
         * @return windowMinutes
         */
        public int getWindowMinutes() {
            return windowMinutes;
        }

        /**
         * 获取触发阈值。
         *
         * @return threshold
         */
        public int getThreshold() {
            return threshold;
        }

        /**
         * 获取告警严重级别。
         *
         * @return severity
         */
        public String getSeverity() {
            return severity;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("pattern", pattern);
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            map.put("severity", severity);
            return map;
        }
    }

    /**
     * 告警配置：通道、去重。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AlertsConfig {

        /** 通道配置列表。 */
        @JsonProperty("channels")
        private List<AlertChannelConfig> channels = List.of(
                new AlertChannelConfig("kafka", "drizzlepal.alerts"),
                new AlertChannelConfig("webhook", ""),
                new AlertChannelConfig("email", "")
        );

        /** 去重配置。 */
        @JsonProperty("deduplication")
        private DeduplicationConfig deduplication = new DeduplicationConfig();

        /**
         * 获取通道配置列表。
         *
         * @return channels
         */
        public List<AlertChannelConfig> getChannels() {
            return channels;
        }

        /**
         * 获取去重配置。
         *
         * @return deduplication
         */
        public DeduplicationConfig getDeduplication() {
            return deduplication;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("channels", channels);
            if (deduplication != null) {
                map.put("deduplication", deduplication.toMap());
            }
            return map;
        }
    }

    /**
     * 告警通道配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AlertChannelConfig {

        /** 通道类型（kafka / webhook / email）。 */
        @JsonProperty("type")
        private String type;

        /** Kafka 主题（type=kafka 时使用）。 */
        @JsonProperty("topic")
        private String topic;

        /** Webhook URL（type=webhook 时使用）。 */
        @JsonProperty("url")
        private String url;

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 无参构造器。 */
        public AlertChannelConfig() {
        }

        /**
         * 构造函数。
         *
         * @param type   通道类型
         * @param target 目标（topic 或 url）
         */
        public AlertChannelConfig(String type, String target) {
            this.type = type;
            if ("kafka".equals(type)) {
                this.topic = target;
            } else if ("webhook".equals(type)) {
                this.url = target;
            }
        }

        /**
         * 获取通道类型。
         *
         * @return type
         */
        public String getType() {
            return type;
        }

        /**
         * 获取 Kafka 主题。
         *
         * @return topic
         */
        public String getTopic() {
            return topic;
        }

        /**
         * 获取 Webhook URL。
         *
         * @return url
         */
        public String getUrl() {
            return url;
        }

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("type", type);
            if (topic != null) {
                map.put("topic", topic);
            }
            if (url != null) {
                map.put("url", url);
            }
            map.put("enabled", enabled);
            return map;
        }
    }

    /**
     * 告警去重配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeduplicationConfig {

        /** 去重窗口（分钟）。 */
        @JsonProperty("window-minutes")
        private int windowMinutes = 15;

        /** 去重键（字段名，逗号分隔）。 */
        @JsonProperty("key-by")
        private String keyBy = "alert_type,resource_id";

        /**
         * 获取去重窗口（分钟）。
         *
         * @return windowMinutes
         */
        public int getWindowMinutes() {
            return windowMinutes;
        }

        /**
         * 获取去重键。
         *
         * @return keyBy
         */
        public String getKeyBy() {
            return keyBy;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("window-minutes", windowMinutes);
            map.put("key-by", keyBy);
            return map;
        }
    }

    /**
     * Sink 配置容器。
     */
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
         *
         * @return mysql
         */
        public MySqlConfig getMysql() {
            return mysql;
        }

        /**
         * 获取 Kafka Sink 配置。
         *
         * @return kafka
         */
        public KafkaSinkConfig getKafka() {
            return kafka;
        }

        /**
         * 获取 Doris Sink 配置。
         *
         * @return doris
         */
        public DorisConfig getDoris() {
            return doris;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * MySQL Sink 配置。
     */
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
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 JDBC URL。
         *
         * @return jdbcUrl
         */
        public String getJdbcUrl() {
            return jdbcUrl;
        }

        /**
         * 获取用户名。
         *
         * @return username
         */
        public String getUsername() {
            return username;
        }

        /**
         * 获取密码。
         *
         * @return password
         */
        public String getPassword() {
            return password;
        }

        /**
         * 获取目标表列表。
         *
         * @return tables
         */
        public List<String> getTables() {
            return tables;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * Kafka Sink 配置。
     */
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
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 bootstrap servers 地址。
         *
         * @return bootstrapServers
         */
        public String getBootstrapServers() {
            return bootstrapServers;
        }

        /**
         * 获取主题配置。
         *
         * @return topics
         */
        public TopicsConfig getTopics() {
            return topics;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * Kafka 主题配置。
     */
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
         *
         * @return metrics
         */
        public String getMetrics() {
            return metrics;
        }

        /**
         * 获取告警主题。
         *
         * @return alerts
         */
        public String getAlerts() {
            return alerts;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("metrics", metrics);
            map.put("alerts", alerts);
            return map;
        }
    }

    /**
     * Doris Sink 配置。
     */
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
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取 FE 节点地址。
         *
         * @return fenodes
         */
        public String getFenodes() {
            return fenodes;
        }

        /**
         * 获取数据库名。
         *
         * @return database
         */
        public String getDatabase() {
            return database;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * 执行环境配置。
     */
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
         *
         * @return checkpointing
         */
        public CheckpointingConfig getCheckpointing() {
            return checkpointing;
        }

        /**
         * 获取并行度配置。
         *
         * @return parallelism
         */
        public ParallelismConfig getParallelism() {
            return parallelism;
        }

        /**
         * 获取重启策略配置。
         *
         * @return restartStrategy
         */
        public RestartStrategyConfig getRestartStrategy() {
            return restartStrategy;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * 检查点配置。
     */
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
         *
         * @return intervalMs
         */
        public long getIntervalMs() {
            return intervalMs;
        }

        /**
         * 获取检查点模式。
         *
         * @return mode
         */
        public String getMode() {
            return mode;
        }

        /**
         * 获取检查点超时（毫秒）。
         *
         * @return timeoutMs
         */
        public long getTimeoutMs() {
            return timeoutMs;
        }

        /**
         * 获取最小暂停间隔（毫秒）。
         *
         * @return minPauseMs
         */
        public long getMinPauseMs() {
            return minPauseMs;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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

    /**
     * 并行度配置。
     */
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
         *
         * @return defaultParallelism
         */
        public int getDefault() {
            return defaultParallelism;
        }

        /**
         * 获取最大并行度。
         *
         * @return maxParallelism
         */
        public int getMax() {
            return maxParallelism;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("default", defaultParallelism);
            map.put("max", maxParallelism);
            return map;
        }
    }

    /**
     * 重启策略配置。
     */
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
         *
         * @return type
         */
        public String getType() {
            return type;
        }

        /**
         * 获取最大重启尝试次数。
         *
         * @return attempts
         */
        public int getAttempts() {
            return attempts;
        }

        /**
         * 获取初始延迟（毫秒）。
         *
         * @return delayMs
         */
        public long getDelayMs() {
            return delayMs;
        }

        /**
         * 获取最大延迟（毫秒）。
         *
         * @return maxDelayMs
         */
        public long getMaxDelayMs() {
            return maxDelayMs;
        }

        /**
         * 获取退避重置阈值（毫秒）。
         *
         * @return resetBackoffThresholdMs
         */
        public long getResetBackoffThresholdMs() {
            return resetBackoffThresholdMs;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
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