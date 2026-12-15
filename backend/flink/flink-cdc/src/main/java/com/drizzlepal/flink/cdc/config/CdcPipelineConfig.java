package com.drizzlepal.flink.cdc.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Flink CDC 管道配置模型，对应 application.yml 中 flink 前缀的配置树。 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CdcPipelineConfig {

    /** Flink 配置根节点。 */
    @JsonProperty("flink")
    private FlinkConfig flink;

    /**
     * 从 YAML 配置文件加载管道配置。
     *
     * <p>
     * 路径不存在时回退到 src/main/resources 下的同名文件。
     * </p>
     *
     * @param path
     *        配置文件路径
     * @return 配置对象
     * @throws IllegalArgumentException
     *         YAML 解析失败时抛出
     */
    public static CdcPipelineConfig load(String path) {
        try {
            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            File file = new File(path);
            if (!file.exists()) {
                // 尝试 classpath
                file = new File("src/main/resources/" + path);
            }
            CdcPipelineConfig config = mapper.readValue(file, CdcPipelineConfig.class);
            if (config.flink == null) {
                config.flink = new FlinkConfig();
            }
            return config;
        } catch (IOException e) {
            throw new IllegalArgumentException("Failed to load config from " + path, e);
        }
    }

    /** 获取Flink 配置根节点。 */
    public FlinkConfig getFlink() {
        return flink;
    }

    /** 转换为 Map 结构，便于日志输出与健康检查。 */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        if (flink != null) {
            map.putAll(flink.toMap());
        }
        return map;
    }

    /** Flink 作业顶层配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class FlinkConfig {
        /** CDC 源配置。 */
        @JsonProperty("cdc")
        private CdcConfig cdc;

        /** Sink 配置。 */
        @JsonProperty("sink")
        private SinkConfig sink;

        /** 执行环境配置。 */
        @JsonProperty("execution")
        private ExecutionConfig execution;

        /** 获取CDC 源配置。 */
        public CdcConfig getCdc() {
            return cdc;
        }

        /** 获取Sink 配置。 */
        public SinkConfig getSink() {
            return sink;
        }

        /** 获取执行环境配置。 */
        public ExecutionConfig getExecution() {
            return execution;
        }

        /** 获取待同步表清单。 */
        public List<TableConfig> getTables() {
            return cdc != null ? cdc.getTables() : List.of();
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (cdc != null) {
                map.put("cdc", cdc.toMap());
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

    /** CDC 源配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CdcConfig {
        /** PostgreSQL 源配置。 */
        @JsonProperty("postgres")
        private PostgresConfig postgres;

        /** 待同步表清单。 */
        @JsonProperty("tables")
        private List<TableConfig> tables;

        /** 获取PostgreSQL 源配置。 */
        public PostgresConfig getPostgres() {
            return postgres;
        }

        /** 获取待同步表清单。 */
        public List<TableConfig> getTables() {
            return tables;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (postgres != null) {
                map.put("postgres", postgres.toMap());
            }
            if (tables != null) {
                map.put("tables", tables);
            }
            return map;
        }
    }

    /** PostgreSQL 源配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PostgresConfig {
        /** 主机名。 */
        @JsonProperty("hostname")
        private String hostname = "localhost";

        /** 端口。 */
        @JsonProperty("port")
        private int port = 5432;

        /** 用户名。 */
        @JsonProperty("username")
        private String username = "postgres";

        /** 密码。 */
        @JsonProperty("password")
        private String password = "postgres";

        /** 数据库名。 */
        @JsonProperty("database-name")
        private String databaseName = "drizzlepal";

        /** 模式名（schema）。 */
        @JsonProperty("schema-name")
        private String schemaName = "public";

        /** 复制槽名。 */
        @JsonProperty("slot-name")
        private String slotName = "flink_cdc_slot";

        /** 逻辑解码插件名。 */
        @JsonProperty("decoding-plugin-name")
        private String decodingPluginName = "pgoutput";

        /** 全量扫描配置。 */
        @JsonProperty("scan")
        private ScanConfig scan = new ScanConfig();

        /** 启动模式配置。 */
        @JsonProperty("startup")
        private StartupConfig startup = new StartupConfig();

        /** 获取主机名。 */
        public String getHostname() {
            return hostname;
        }

        /** 获取端口。 */
        public int getPort() {
            return port;
        }

        /** 获取用户名。 */
        public String getUsername() {
            return username;
        }

        /** 获取密码。 */
        public String getPassword() {
            return password;
        }

        /** 获取数据库名。 */
        public String getDatabaseName() {
            return databaseName;
        }

        /** 获取模式名（schema）。 */
        public String getSchemaName() {
            return schemaName;
        }

        /** 获取复制槽名。 */
        public String getSlotName() {
            return slotName;
        }

        /** 获取逻辑解码插件名。 */
        public String getDecodingPluginName() {
            return decodingPluginName;
        }

        /** 获取全量扫描配置。 */
        public ScanConfig getScan() {
            return scan;
        }

        /** 获取启动模式配置。 */
        public StartupConfig getStartup() {
            return startup;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("hostname", hostname);
            map.put("port", port);
            map.put("username", username);
            map.put("password", password);
            map.put("database-name", databaseName);
            map.put("schema-name", schemaName);
            map.put("slot-name", slotName);
            map.put("decoding-plugin-name", decodingPluginName);
            if (scan != null) {
                map.put("scan", scan.toMap());
            }
            if (startup != null) {
                map.put("startup", startup.toMap());
            }
            return map;
        }
    }

    /** 全量扫描分片配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ScanConfig {
        /** 并行度。 */
        @JsonProperty("parallelism")
        private int parallelism = 4;

        /** 获取并行度。 */
        public int getParallelism() {
            return parallelism;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("parallelism", parallelism);
            return map;
        }
    }

    /** 启动模式配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StartupConfig {
        /** 模式。 */
        @JsonProperty("mode")
        private String mode = "initial";

        /** 获取模式。 */
        public String getMode() {
            return mode;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("mode", mode);
            return map;
        }
    }

    /** 待同步表配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TableConfig {
        /** 名称。 */
        @JsonProperty("name")
        private String name;

        /** 覆盖全局 Sink 的启用列表。 */
        @JsonProperty("sink")
        private List<String> sinks;

        /** 获取名称。 */
        public String getName() {
            return name;
        }

        /** 获取覆盖全局 Sink 的启用列表。 */
        public List<String> getSinks() {
            return sinks;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("name", name);
            if (sinks != null) {
                map.put("sinks", sinks);
            }
            return map;
        }
    }

    /** Sink 汇总配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SinkConfig {
        /** Doris Sink 配置。 */
        @JsonProperty("doris")
        private DorisConfig doris = new DorisConfig();

        /** ClickHouse Sink 配置。 */
        @JsonProperty("clickhouse")
        private ClickHouseConfig clickhouse = new ClickHouseConfig();

        /** MySQL Sink 配置。 */
        @JsonProperty("mysql")
        private MySqlConfig mysql = new MySqlConfig();

        /** Kafka Sink 配置。 */
        @JsonProperty("kafka")
        private KafkaConfig kafka = new KafkaConfig();

        /** 获取 Doris Sink 配置。 */
        public DorisConfig getDoris() {
            return doris;
        }

        /** 获取 ClickHouse Sink 配置。 */
        public ClickHouseConfig getClickhouse() {
            return clickhouse;
        }

        /** 获取 MySQL Sink 配置。 */
        public MySqlConfig getMysql() {
            return mysql;
        }

        /** 获取 Kafka Sink 配置。 */
        public KafkaConfig getKafka() {
            return kafka;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("doris", doris != null ? doris.toMap() : null);
            map.put("clickhouse", clickhouse != null ? clickhouse.toMap() : null);
            map.put("mysql", mysql != null ? mysql.toMap() : null);
            map.put("kafka", kafka != null ? kafka.toMap() : null);
            return map;
        }
    }

    /** Doris Sink 配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DorisConfig {
        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = false;

        /** FE 节点地址。 */
        @JsonProperty("fenodes")
        private String fenodes = "localhost:8030";

        /** 用户名。 */
        @JsonProperty("username")
        private String username = "root";

        /** 密码。 */
        @JsonProperty("password")
        private String password = "";

        /** 数据库名。 */
        @JsonProperty("database")
        private String database = "drizzlepal";

        /** Sink 配置。 */
        @JsonProperty("sink")
        private DorisSinkConfig sink = new DorisSinkConfig();

        /** 是否启用。 */
        public boolean isEnabled() {
            return enabled;
        }

        /** 获取 FE 节点地址。 */
        public String getFenodes() {
            return fenodes;
        }

        /** 获取用户名。 */
        public String getUsername() {
            return username;
        }

        /** 获取密码。 */
        public String getPassword() {
            return password;
        }

        /** 获取数据库名。 */
        public String getDatabase() {
            return database;
        }

        /** 获取 Sink 配置。 */
        public DorisSinkConfig getSink() {
            return sink;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("fenodes", fenodes);
            map.put("username", username);
            map.put("password", password);
            map.put("database", database);
            if (sink != null) {
                map.put("sink", sink.toMap());
            }
            return map;
        }
    }

    /** Doris 写入参数。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DorisSinkConfig {
        /** 是否启用删除。 */
        @JsonProperty("enable-delete")
        private boolean enableDelete = true;

        /** 导入标签前缀。 */
        @JsonProperty("label-prefix")
        private String labelPrefix = "flink_cdc";

        /** 批次大小。 */
        @JsonProperty("batch-size")
        private int batchSize = 1000;

        /** 批次间隔（毫秒）。 */
        @JsonProperty("batch-interval-ms")
        private int batchIntervalMs = 5000;

        /** 是否启用删除。 */
        public boolean isEnableDelete() {
            return enableDelete;
        }

        /** 获取导入标签前缀。 */
        public String getLabelPrefix() {
            return labelPrefix;
        }

        /** 获取批次大小。 */
        public int getBatchSize() {
            return batchSize;
        }

        /** 获取批次间隔（毫秒）。 */
        public int getBatchIntervalMs() {
            return batchIntervalMs;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enable-delete", enableDelete);
            map.put("label-prefix", labelPrefix);
            map.put("batch-size", batchSize);
            map.put("batch-interval-ms", batchIntervalMs);
            return map;
        }
    }

    /** ClickHouse Sink 配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ClickHouseConfig {
        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = false;

        /** JDBC 连接地址。 */
        @JsonProperty("jdbc-url")
        private String jdbcUrl = "jdbc:clickhouse://localhost:8123/drizzlepal";

        /** 用户名。 */
        @JsonProperty("username")
        private String username = "default";

        /** 密码。 */
        @JsonProperty("password")
        private String password = "";

        /** Sink 配置。 */
        @JsonProperty("sink")
        private ClickHouseSinkConfig sink = new ClickHouseSinkConfig();

        /** 是否启用。 */
        public boolean isEnabled() {
            return enabled;
        }

        /** 获取 JDBC 连接地址。 */
        public String getJdbcUrl() {
            return jdbcUrl;
        }

        /** 获取用户名。 */
        public String getUsername() {
            return username;
        }

        /** 获取密码。 */
        public String getPassword() {
            return password;
        }

        /** 获取 Sink 配置。 */
        public ClickHouseSinkConfig getSink() {
            return sink;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("jdbc-url", jdbcUrl);
            map.put("username", username);
            map.put("password", password);
            if (sink != null) {
                map.put("sink", sink.toMap());
            }
            return map;
        }
    }

    /** ClickHouse 写入参数。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ClickHouseSinkConfig {
        /** 批次大小。 */
        @JsonProperty("batch-size")
        private int batchSize = 1000;

        /** 刷写间隔（毫秒）。 */
        @JsonProperty("flush-interval-ms")
        private int flushIntervalMs = 5000;

        /** 获取批次大小。 */
        public int getBatchSize() {
            return batchSize;
        }

        /** 获取刷写间隔（毫秒）。 */
        public int getFlushIntervalMs() {
            return flushIntervalMs;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("batch-size", batchSize);
            map.put("flush-interval-ms", flushIntervalMs);
            return map;
        }
    }

    /** MySQL Sink 配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MySqlConfig {
        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = true;

        /** JDBC 连接地址。 */
        @JsonProperty("jdbc-url")
        private String jdbcUrl = "jdbc:mysql://localhost:3306/drizzlepal_sync?useSSL=false&serverTimezone=UTC";

        /** 用户名。 */
        @JsonProperty("username")
        private String username = "root";

        /** 密码。 */
        @JsonProperty("password")
        private String password = "root";

        /** Sink 配置。 */
        @JsonProperty("sink")
        private MySqlSinkConfig sink = new MySqlSinkConfig();

        /** 是否启用。 */
        public boolean isEnabled() {
            return enabled;
        }

        /** 获取 JDBC 连接地址。 */
        public String getJdbcUrl() {
            return jdbcUrl;
        }

        /** 获取用户名。 */
        public String getUsername() {
            return username;
        }

        /** 获取密码。 */
        public String getPassword() {
            return password;
        }

        /** 获取 Sink 配置。 */
        public MySqlSinkConfig getSink() {
            return sink;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("jdbc-url", jdbcUrl);
            map.put("username", username);
            map.put("password", password);
            if (sink != null) {
                map.put("sink", sink.toMap());
            }
            return map;
        }
    }

    /** MySQL 写入参数。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MySqlSinkConfig {
        /** 批次大小。 */
        @JsonProperty("batch-size")
        private int batchSize = 100;

        /** 刷写间隔（毫秒）。 */
        @JsonProperty("flush-interval-ms")
        private int flushIntervalMs = 1000;

        /** 并行度。 */
        @JsonProperty("parallelism")
        private int parallelism = 4;

        /** 获取批次大小。 */
        public int getBatchSize() {
            return batchSize;
        }

        /** 获取刷写间隔（毫秒）。 */
        public int getFlushIntervalMs() {
            return flushIntervalMs;
        }

        /** 获取并行度。 */
        public int getParallelism() {
            return parallelism;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("batch-size", batchSize);
            map.put("flush-interval-ms", flushIntervalMs);
            map.put("parallelism", parallelism);
            return map;
        }
    }

    /** Kafka Sink 配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KafkaConfig {
        /** 是否启用。 */
        @JsonProperty("enabled")
        private boolean enabled = false;

        /** Kafka 引导服务器地址。 */
        @JsonProperty("bootstrap-servers")
        private String bootstrapServers = "localhost:9092";

        /** 主题前缀。 */
        @JsonProperty("topic-prefix")
        private String topicPrefix = "drizzlepal.cdc";

        /** Sink 配置。 */
        @JsonProperty("sink")
        private KafkaSinkConfig sink = new KafkaSinkConfig();

        /** 是否启用。 */
        public boolean isEnabled() {
            return enabled;
        }

        /** 获取 Kafka 引导服务器地址。 */
        public String getBootstrapServers() {
            return bootstrapServers;
        }

        /** 获取主题前缀。 */
        public String getTopicPrefix() {
            return topicPrefix;
        }

        /** 获取 Sink 配置。 */
        public KafkaSinkConfig getSink() {
            return sink;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("enabled", enabled);
            map.put("bootstrap-servers", bootstrapServers);
            map.put("topic-prefix", topicPrefix);
            if (sink != null) {
                map.put("sink", sink.toMap());
            }
            return map;
        }
    }

    /** Kafka 写入参数。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class KafkaSinkConfig {
        /** 键序列化格式。 */
        @JsonProperty("key.format")
        private String keyFormat = "json";

        /** 值序列化格式。 */
        @JsonProperty("value.format")
        private String valueFormat = "json";

        /** 投递语义。 */
        @JsonProperty("delivery-guarantee")
        private String deliveryGuarantee = "exactly-once";

        /** 获取键序列化格式。 */
        public String getKeyFormat() {
            return keyFormat;
        }

        /** 获取值序列化格式。 */
        public String getValueFormat() {
            return valueFormat;
        }

        /** 获取投递语义。 */
        public String getDeliveryGuarantee() {
            return deliveryGuarantee;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("key.format", keyFormat);
            map.put("value.format", valueFormat);
            map.put("delivery-guarantee", deliveryGuarantee);
            return map;
        }
    }

    /** Flink 运行时配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExecutionConfig {
        /** 检查点配置。 */
        @JsonProperty("checkpointing")
        private CheckpointingConfig checkpointing = new CheckpointingConfig();

        /** 状态后端配置。 */
        @JsonProperty("state")
        private StateConfig state = new StateConfig();

        /** 重启策略配置。 */
        @JsonProperty("restart-strategy")
        private RestartStrategyConfig restartStrategy = new RestartStrategyConfig();

        /** 并行度。 */
        @JsonProperty("parallelism")
        private ParallelismConfig parallelism = new ParallelismConfig();

        /** 获取检查点配置。 */
        public CheckpointingConfig getCheckpointing() {
            return checkpointing;
        }

        /** 获取状态后端配置。 */
        public StateConfig getState() {
            return state;
        }

        /** 获取重启策略配置。 */
        public RestartStrategyConfig getRestartStrategy() {
            return restartStrategy;
        }

        /** 获取并行度。 */
        public ParallelismConfig getParallelism() {
            return parallelism;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (checkpointing != null) {
                map.put("checkpointing", checkpointing.toMap());
            }
            if (state != null) {
                map.put("state", state.toMap());
            }
            if (restartStrategy != null) {
                map.put("restart-strategy", restartStrategy.toMap());
            }
            if (parallelism != null) {
                map.put("parallelism", parallelism.toMap());
            }
            return map;
        }
    }

    /** 检查点配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CheckpointingConfig {
        /** 间隔（毫秒）。 */
        @JsonProperty("interval-ms")
        private long intervalMs = 60000;

        /** 模式。 */
        @JsonProperty("mode")
        private String mode = "EXACTLY_ONCE";

        /** 超时（毫秒）。 */
        @JsonProperty("timeout-ms")
        private long timeoutMs = 600000;

        /** 检查点最小暂停（毫秒）。 */
        @JsonProperty("min-pause-ms")
        private long minPauseMs = 10000;

        /** 最大并发检查点数。 */
        @JsonProperty("max-concurrent-checkpoints")
        private int maxConcurrentCheckpoints = 1;

        /** 外部化检查点清理策略。 */
        @JsonProperty("externalized-checkpoint-cleanup")
        private String externalizedCheckpointCleanup = "RETAIN_ON_CANCELLATION";

        /** 获取间隔（毫秒）。 */
        public long getIntervalMs() {
            return intervalMs;
        }

        /** 获取模式。 */
        public String getMode() {
            return mode;
        }

        /** 获取超时（毫秒）。 */
        public long getTimeoutMs() {
            return timeoutMs;
        }

        /** 获取检查点最小暂停（毫秒）。 */
        public long getMinPauseMs() {
            return minPauseMs;
        }

        /** 获取最大并发检查点数。 */
        public int getMaxConcurrentCheckpoints() {
            return maxConcurrentCheckpoints;
        }

        /** 获取外部化检查点清理策略。 */
        public String getExternalizedCheckpointCleanup() {
            return externalizedCheckpointCleanup;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("interval-ms", intervalMs);
            map.put("mode", mode);
            map.put("timeout-ms", timeoutMs);
            map.put("min-pause-ms", minPauseMs);
            map.put("max-concurrent-checkpoints", maxConcurrentCheckpoints);
            map.put("externalized-checkpoint-cleanup", externalizedCheckpointCleanup);
            return map;
        }
    }

    /** 状态后端配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class StateConfig {
        /** 状态后端类型。 */
        @JsonProperty("backend")
        private String backend = "rocksdb";

        /** RocksDB 参数。 */
        @JsonProperty("rocksdb")
        private RocksDbConfig rocksdb = new RocksDbConfig();

        /** 获取状态后端类型。 */
        public String getBackend() {
            return backend;
        }

        /** 获取 RocksDB 参数。 */
        public RocksDbConfig getRocksdb() {
            return rocksdb;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("backend", backend);
            if (rocksdb != null) {
                map.put("rocksdb", rocksdb.toMap());
            }
            return map;
        }
    }

    /** RocksDB 状态后端参数。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RocksDbConfig {
        /** 是否托管内存。 */
        @JsonProperty("memory-managed")
        private boolean memoryManaged = true;

        /** 写缓冲大小。 */
        @JsonProperty("write-buffer-size")
        private String writeBufferSize = "128MB";

        /** LevelBase 目标大小。 */
        @JsonProperty("compaction-level-max-size-level-base")
        private String compactionLevelMaxSizeLevelBase = "160MB";

        /** 是否托管内存。 */
        public boolean isMemoryManaged() {
            return memoryManaged;
        }

        /** 获取写缓冲大小。 */
        public String getWriteBufferSize() {
            return writeBufferSize;
        }

        /** 获取 LevelBase 目标大小。 */
        public String getCompactionLevelMaxSizeLevelBase() {
            return compactionLevelMaxSizeLevelBase;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("memory-managed", memoryManaged);
            map.put("write-buffer-size", writeBufferSize);
            map.put("compaction-level-max-size-level-base", compactionLevelMaxSizeLevelBase);
            return map;
        }
    }

    /** 重启策略配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RestartStrategyConfig {
        /** 类型。 */
        @JsonProperty("type")
        private String type = "exponential-delay";

        /** 尝试次数。 */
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

        /** 区间内最大失败次数。 */
        @JsonProperty("max-failures-per-interval")
        private int maxFailuresPerInterval = 3;

        /** 失败率统计区间（毫秒）。 */
        @JsonProperty("failure-rate-interval-ms")
        private long failureRateIntervalMs = 60000;

        /** 获取类型。 */
        public String getType() {
            return type;
        }

        /** 获取尝试次数。 */
        public int getAttempts() {
            return attempts;
        }

        /** 获取初始延迟（毫秒）。 */
        public long getDelayMs() {
            return delayMs;
        }

        /** 获取最大延迟（毫秒）。 */
        public long getMaxDelayMs() {
            return maxDelayMs;
        }

        /** 获取退避重置阈值（毫秒）。 */
        public long getResetBackoffThresholdMs() {
            return resetBackoffThresholdMs;
        }

        /** 获取区间内最大失败次数。 */
        public int getMaxFailuresPerInterval() {
            return maxFailuresPerInterval;
        }

        /** 获取失败率统计区间（毫秒）。 */
        public long getFailureRateIntervalMs() {
            return failureRateIntervalMs;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("type", type);
            map.put("attempts", attempts);
            map.put("delay-ms", delayMs);
            map.put("max-delay-ms", maxDelayMs);
            map.put("reset-backoff-threshold-ms", resetBackoffThresholdMs);
            map.put("max-failures-per-interval", maxFailuresPerInterval);
            map.put("failure-rate-interval-ms", failureRateIntervalMs);
            return map;
        }
    }

    /** 并行度配置。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ParallelismConfig {
        /** 默认并行度。 */
        @JsonProperty("default")
        private int defaultParallelism = 4;

        /** 最大并行度。 */
        @JsonProperty("max")
        private int maxParallelism = 16;

        /** 获取 default。 */
        public int getDefault() {
            return defaultParallelism;
        }

        /** 获取 max。 */
        public int getMax() {
            return maxParallelism;
        }

        /** 转换为 Map 结构，便于日志输出与健康检查。 */
        public Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("default", defaultParallelism);
            map.put("max", maxParallelism);
            return map;
        }
    }
}