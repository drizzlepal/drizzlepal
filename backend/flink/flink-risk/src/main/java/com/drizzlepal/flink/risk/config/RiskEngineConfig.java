package com.drizzlepal.flink.risk.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 风控引擎配置根类，支持从 YAML 文件加载。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class RiskEngineConfig {

    /** Flink 运行时配置。 */
    @JsonProperty("flink")
    private FlinkConfig flink;

    /**
     * 从 YAML 文件加载配置。
     *
     * @param path 配置文件路径
     * @return 解析后的配置对象
     * @throws IllegalArgumentException 读取或解析失败时抛出
     */
    public static RiskEngineConfig load(String path) {
        try {
            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            File file = new File(path);
            if (!file.exists()) {
                file = new File("src/main/resources/" + path);
            }
            RiskEngineConfig config = mapper.readValue(file, RiskEngineConfig.class);
            if (config.flink == null) {
                config.flink = new FlinkConfig();
            }
            return config;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to load config from " + path, e);
        }
    }

    /**
     * 获取 Flink 运行时配置。
     *
     * @return flink 配置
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

        /** 风控业务配置。 */
        @JsonProperty("risk")
        private RiskConfig risk;

        /**
         * 获取风控业务配置。
         *
         * @return risk
         */
        public RiskConfig getRisk() {
            return risk;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (risk != null) {
                map.put("risk", risk.toMap());
            }
            return map;
        }
    }

    /**
     * 风控业务核心配置。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RiskConfig {

        /** Kafka 源/汇配置。 */
        @JsonProperty("kafka")
        private KafkaConfig kafka;

        /** 状态后端配置。 */
        @JsonProperty("state")
        private StateConfig state;

        /** 规则配置。 */
        @JsonProperty("rules")
        private RulesConfig rules;

        /** CEP 模式配置。 */
        @JsonProperty("cep")
        private CepConfig cep;

        /** 特征工程配置。 */
        @JsonProperty("features")
        private FeaturesConfig features;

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
         * 获取规则配置。
         *
         * @return rules
         */
        public RulesConfig getRules() {
            return rules;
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
         * 获取特征工程配置。
         *
         * @return features
         */
        public FeaturesConfig getFeatures() {
            return features;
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
            if (rules != null) {
                map.put("rules", rules.toMap());
            }
            if (cep != null) {
                map.put("cep", cep.toMap());
            }
            if (features != null) {
                map.put("features", features.toMap());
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
        private String consumerGroup = "flink-risk-engine";

        /** 订阅的主题列表。 */
        @JsonProperty("topics")
        private List<String> topics = List.of("drizzlepal.risk.events");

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
        private String writeBufferSize = "256MB";

        /** 压缩级别最大尺寸基准。 */
        @JsonProperty("compaction-level-max-size-level-base")
        private String compactionLevelMaxSizeLevelBase = "512MB";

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

        /** 用户画像 TTL（毫秒）。 */
        @JsonProperty("user-profile")
        private long userProfile = 86400000;

        /** 设备画像 TTL（毫秒）。 */
        @JsonProperty("device-profile")
        private long deviceProfile = 604800000;

        /** IP 画像 TTL（毫秒）。 */
        @JsonProperty("ip-profile")
        private long ipProfile = 259200000;

        /** 规则缓存 TTL（毫秒）。 */
        @JsonProperty("rule-cache")
        private long ruleCache = 3600000;

        /**
         * 获取用户画像 TTL（毫秒）。
         *
         * @return userProfile
         */
        public long getUserProfile() {
            return userProfile;
        }

        /**
         * 获取设备画像 TTL（毫秒）。
         *
         * @return deviceProfile
         */
        public long getDeviceProfile() {
            return deviceProfile;
        }

        /**
         * 获取 IP 画像 TTL（毫秒）。
         *
         * @return ipProfile
         */
        public long getIpProfile() {
            return ipProfile;
        }

        /**
         * 获取规则缓存 TTL（毫秒）。
         *
         * @return ruleCache
         */
        public long getRuleCache() {
            return ruleCache;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("user-profile", userProfile);
            map.put("device-profile", deviceProfile);
            map.put("ip-profile", ipProfile);
            map.put("rule-cache", ruleCache);
            return map;
        }
    }

    /**
     * 规则配置容器。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RulesConfig {

        /** 登录规则。 */
        @JsonProperty("login")
        private LoginRules login = new LoginRules();

        /** 注册规则。 */
        @JsonProperty("register")
        private RegisterRules register = new RegisterRules();

        /** 交易规则。 */
        @JsonProperty("transaction")
        private TransactionRules transaction = new TransactionRules();

        /**
         * 获取登录规则。
         *
         * @return login
         */
        public LoginRules getLogin() {
            return login;
        }

        /**
         * 获取注册规则。
         *
         * @return register
         */
        public RegisterRules getRegister() {
            return register;
        }

        /**
         * 获取交易规则。
         *
         * @return transaction
         */
        public TransactionRules getTransaction() {
            return transaction;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (login != null) {
                map.put("login", login.toMap());
            }
            if (register != null) {
                map.put("register", register.toMap());
            }
            if (transaction != null) {
                map.put("transaction", transaction.toMap());
            }
            return map;
        }
    }

    /**
     * 登录相关规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LoginRules {

        /** 最大失败次数规则。 */
        @JsonProperty("max-failures")
        private MaxFailuresRule maxFailures = new MaxFailuresRule();

        /** 地理位置异常规则。 */
        @JsonProperty("geo-anomaly")
        private GeoAnomalyRule geoAnomaly = new GeoAnomalyRule();

        /** 设备变更规则。 */
        @JsonProperty("device-change")
        private DeviceChangeRule deviceChange = new DeviceChangeRule();

        /** IP 信誉规则。 */
        @JsonProperty("ip-reputation")
        private IpReputationRule ipReputation = new IpReputationRule();

        /**
         * 获取最大失败次数规则。
         *
         * @return maxFailures
         */
        public MaxFailuresRule getMaxFailures() {
            return maxFailures;
        }

        /**
         * 获取地理位置异常规则。
         *
         * @return geoAnomaly
         */
        public GeoAnomalyRule getGeoAnomaly() {
            return geoAnomaly;
        }

        /**
         * 获取设备变更规则。
         *
         * @return deviceChange
         */
        public DeviceChangeRule getDeviceChange() {
            return deviceChange;
        }

        /**
         * 获取 IP 信誉规则。
         *
         * @return ipReputation
         */
        public IpReputationRule getIpReputation() {
            return ipReputation;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("max-failures", maxFailures != null ? maxFailures.toMap() : null);
            map.put("geo-anomaly", geoAnomaly != null ? geoAnomaly.toMap() : null);
            map.put("device-change", deviceChange != null ? deviceChange.toMap() : null);
            map.put("ip-reputation", ipReputation != null ? ipReputation.toMap() : null);
            return map;
        }
    }

    /**
     * 最大失败次数规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MaxFailuresRule {

        /** 时间窗口（分钟）。 */
        @JsonProperty("window-minutes")
        private int windowMinutes = 15;

        /** 触发阈值。 */
        @JsonProperty("threshold")
        private int threshold = 5;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "LOCK_ACCOUNT";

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
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 地理位置异常规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class GeoAnomalyRule {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "REQUIRE_MFA";

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 设备变更规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeviceChangeRule {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "REQUIRE_MFA";

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("action", action);
            return map;
        }
    }

    /**
     * IP 信誉规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class IpReputationRule {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 阈值。 */
        @JsonProperty("threshold")
        private double threshold = 0.7;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "BLOCK";

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取阈值。
         *
         * @return threshold
         */
        public double getThreshold() {
            return threshold;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("threshold", threshold);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 注册相关规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RegisterRules {

        /** IP 频率限制规则。 */
        @JsonProperty("ip-frequency")
        private IpFrequencyRule ipFrequency = new IpFrequencyRule();

        /** 设备复用规则。 */
        @JsonProperty("device-reuse")
        private DeviceReuseRule deviceReuse = new DeviceReuseRule();

        /**
         * 获取 IP 频率限制规则。
         *
         * @return ipFrequency
         */
        public IpFrequencyRule getIpFrequency() {
            return ipFrequency;
        }

        /**
         * 获取设备复用规则。
         *
         * @return deviceReuse
         */
        public DeviceReuseRule getDeviceReuse() {
            return deviceReuse;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("ip-frequency", ipFrequency != null ? ipFrequency.toMap() : null);
            map.put("device-reuse", deviceReuse != null ? deviceReuse.toMap() : null);
            return map;
        }
    }

    /**
     * IP 频率限制规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class IpFrequencyRule {

        /** 时间窗口（分钟）。 */
        @JsonProperty("window-minutes")
        private int windowMinutes = 60;

        /** 触发阈值。 */
        @JsonProperty("threshold")
        private int threshold = 10;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "BLOCK_IP";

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
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 设备复用规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeviceReuseRule {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "FLAG";

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 交易相关规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TransactionRules {

        /** 大额交易规则。 */
        @JsonProperty("large-amount")
        private LargeAmountRule largeAmount = new LargeAmountRule();

        /** 高频交易规则。 */
        @JsonProperty("high-frequency")
        private HighFrequencyRule highFrequency = new HighFrequencyRule();

        /** 异常收款方规则。 */
        @JsonProperty("abnormal-payee")
        private AbnormalPayeeRule abnormalPayee = new AbnormalPayeeRule();

        /**
         * 获取大额交易规则。
         *
         * @return largeAmount
         */
        public LargeAmountRule getLargeAmount() {
            return largeAmount;
        }

        /**
         * 获取高频交易规则。
         *
         * @return highFrequency
         */
        public HighFrequencyRule getHighFrequency() {
            return highFrequency;
        }

        /**
         * 获取异常收款方规则。
         *
         * @return abnormalPayee
         */
        public AbnormalPayeeRule getAbnormalPayee() {
            return abnormalPayee;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("large-amount", largeAmount != null ? largeAmount.toMap() : null);
            map.put("high-frequency", highFrequency != null ? highFrequency.toMap() : null);
            map.put("abnormal-payee", abnormalPayee != null ? abnormalPayee.toMap() : null);
            return map;
        }
    }

    /**
     * 大额交易规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LargeAmountRule {

        /** 阈值（金额）。 */
        @JsonProperty("threshold")
        private double threshold = 10000;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "REQUIRE_APPROVAL";

        /**
         * 获取阈值（金额）。
         *
         * @return threshold
         */
        public double getThreshold() {
            return threshold;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("threshold", threshold);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 高频交易规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class HighFrequencyRule {

        /** 时间窗口（分钟）。 */
        @JsonProperty("window-minutes")
        private int windowMinutes = 5;

        /** 触发阈值。 */
        @JsonProperty("threshold")
        private int threshold = 20;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "FLAG";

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
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            map.put("action", action);
            return map;
        }
    }

    /**
     * 异常收款方规则。
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AbnormalPayeeRule {

        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** 动作。 */
        @JsonProperty("action")
        private String action = "REQUIRE_APPROVAL";

        /**
         * 判断是否启用。
         *
         * @return enabled
         */
        public boolean isEnabled() {
            return enabled;
        }

        /**
         * 获取动作。
         *
         * @return action
         */
        public String getAction() {
            return action;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         *
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("action", action);
            return map;
        }
    }

    // ===== 以下类已修复，保持不变 =====

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CepConfig {

        /** 暴力破解检测配置。 */
        @JsonProperty("brute-force")
        private CepPatternConfig bruteForce = new CepPatternConfig();

        /** 凭证填充检测配置。 */
        @JsonProperty("credential-stuffing")
        private CepPatternConfig credentialStuffing = new CepPatternConfig();

        /** 会话劫持检测配置。 */
        @JsonProperty("session-hijack")
        private CepPatternConfig sessionHijack = new CepPatternConfig();

        /**
         * 获取暴力破解检测配置。
         * @return bruteForce
         */
        public CepPatternConfig getBruteForce() {
            return bruteForce;
        }

        /**
         * 获取凭证填充检测配置。
         * @return credentialStuffing
         */
        public CepPatternConfig getCredentialStuffing() {
            return credentialStuffing;
        }

        /**
         * 获取会话劫持检测配置。
         * @return sessionHijack
         */
        public CepPatternConfig getSessionHijack() {
            return sessionHijack;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("brute-force", bruteForce != null ? bruteForce.toMap() : null);
            map.put("credential-stuffing", credentialStuffing != null ? credentialStuffing.toMap() : null);
            map.put("session-hijack", sessionHijack != null ? sessionHijack.toMap() : null);
            return map;
        }
    }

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

        /**
         * 获取 CEP 模式字符串。
         * @return pattern
         */
        public String getPattern() {
            return pattern;
        }

        /**
         * 获取时间窗口（分钟）。
         * @return windowMinutes
         */
        public int getWindowMinutes() {
            return windowMinutes;
        }

        /**
         * 获取触发阈值。
         * @return threshold
         */
        public int getThreshold() {
            return threshold;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("pattern", pattern);
            map.put("window-minutes", windowMinutes);
            map.put("threshold", threshold);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FeaturesConfig {

        /** 滑动窗口配置列表。 */
        @JsonProperty("windows")
        private List<WindowConfig> windows = List.of(
                new WindowConfig("1min", 1, 1),
                new WindowConfig("5min", 5, 1),
                new WindowConfig("15min", 15, 5),
                new WindowConfig("1hour", 60, 15),
                new WindowConfig("1day", 1440, 60)
        );

        /** 用户画像特征字段列表。 */
        @JsonProperty("user-profile")
        private List<String> userProfile = List.of(
                "login_count_1m", "login_fail_count_15m", "unique_ips_1h",
                "unique_devices_1d", "last_login_time", "last_login_ip",
                "last_login_device", "login_success_rate_1d"
        );

        /** 设备画像特征字段列表。 */
        @JsonProperty("device-profile")
        private List<String> deviceProfile = List.of(
                "user_count_1d", "login_count_1h", "fail_count_15m",
                "ip_count_1h", "first_seen", "last_seen"
        );

        /** IP 画像特征字段列表。 */
        @JsonProperty("ip-profile")
        private List<String> ipProfile = List.of(
                "user_count_1d", "login_count_1h", "fail_count_15m",
                "device_count_1h", "country", "city", "isp", "reputation_score"
        );

        /**
         * 获取窗口配置列表。
         * @return windows
         */
        public List<WindowConfig> getWindows() {
            return windows;
        }

        /**
         * 获取用户画像特征字段列表。
         * @return userProfile
         */
        public List<String> getUserProfile() {
            return userProfile;
        }

        /**
         * 获取设备画像特征字段列表。
         * @return deviceProfile
         */
        public List<String> getDeviceProfile() {
            return deviceProfile;
        }

        /**
         * 获取 IP 画像特征字段列表。
         * @return ipProfile
         */
        public List<String> getIpProfile() {
            return ipProfile;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("windows", windows);
            map.put("user-profile", userProfile);
            map.put("device-profile", deviceProfile);
            map.put("ip-profile", ipProfile);
            return map;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class WindowConfig {

        /** 窗口名称。 */
        @JsonProperty("name")
        private String name;

        /** 窗口大小（分钟）。 */
        @JsonProperty("size-minutes")
        private int sizeMinutes;

        /** 滑动步长（分钟）。 */
        @JsonProperty("slide-minutes")
        private int slideMinutes;

        /** 无参构造器（Jackson 反序列化需要）。 */
        public WindowConfig() {
        }

        /**
         * 构造函数。
         *
         * @param name         窗口名称
         * @param sizeMinutes  窗口大小（分钟）
         * @param slideMinutes 滑动步长（分钟）
         */
        public WindowConfig(String name, int sizeMinutes, int slideMinutes) {
            this.name = name;
            this.sizeMinutes = sizeMinutes;
            this.slideMinutes = slideMinutes;
        }

        /**
         * 获取窗口名称。
         * @return name
         */
        public String getName() {
            return name;
        }

        /**
         * 获取窗口大小（分钟）。
         * @return sizeMinutes
         */
        public int getSizeMinutes() {
            return sizeMinutes;
        }

        /**
         * 获取滑动步长（分钟）。
         * @return slideMinutes
         */
        public int getSlideMinutes() {
            return slideMinutes;
        }

        /**
         * 转为 Map，用于 Flink 全局参数传递。
         * @return 配置 Map
         */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("name", name);
            map.put("size-minutes", sizeMinutes);
            map.put("slide-minutes", slideMinutes);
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
        private long intervalMs = 30000;

        /** 检查点模式（EXACTLY_ONCE / AT_LEAST_ONCE）。 */
        @JsonProperty("mode")
        private String mode = "EXACTLY_ONCE";

        /** 检查点超时（毫秒）。 */
        @JsonProperty("timeout-ms")
        private long timeoutMs = 300000;

        /** 两次检查点之间的最小暂停（毫秒）。 */
        @JsonProperty("min-pause-ms")
        private long minPauseMs = 10000;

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
        private int defaultParallelism = 8;

        /** 最大并行度。 */
        @JsonProperty("max")
        private int maxParallelism = 32;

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
        private long delayMs = 10000;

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