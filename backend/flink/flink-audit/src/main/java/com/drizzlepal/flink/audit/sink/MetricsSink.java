package com.drizzlepal.flink.audit.sink;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import org.apache.flink.connector.base.DeliveryGuarantee;
import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.functions.sink.SinkFunction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Locale;

/**
 * 窗口指标多端 Sink。
 *
 * <p>按配置 {@code flink.audit.sink} 把 {@link AuditMetrics} 写到多个下游：</p>
 * <ul>
 *   <li>Kafka（实时仪表盘）：主题取自 {@code sink.kafka.topics.metrics}，JSON 报文，至少一次语义；</li>
 *   <li>MySQL（实时聚合表）：{@code sink.mysql.enabled=true} 时启用，见 {@link MySqlMetricsSink}；</li>
 *   <li>Doris（离线分析）：配置项保留，落库由外部离线链路按 Kafka 数据完成。</li>
 * </ul>
 */
public final class MetricsSink {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(MetricsSink.class);

    /** 默认指标主题。 */
    public static final String DEFAULT_METRICS_TOPIC = "drizzlepal.audit.metrics.realtime";

    /** 默认聚合表。 */
    public static final String DEFAULT_METRICS_TABLE = "audit_metrics_10s";

    /** Kafka Sink 算子名称。 */
    public static final String KAFKA_SINK_NAME = "audit-metrics-kafka-sink";

    /** MySQL Sink 算子名称。 */
    public static final String MYSQL_SINK_NAME = "audit-metrics-mysql-sink";

    /**
     * 工具类禁止实例化。
     */
    private MetricsSink() {
    }

    /**
     * 把指标流挂载到所有已启用的下游。
     *
     * @param metrics 指标流
     * @param config  作业配置
     */
    public static void create(DataStream<AuditMetrics> metrics, AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.SinkConfig sink = sinkConfig(config);
        if (sink.getKafka() != null && sink.getKafka().isEnabled()) {
            metrics.sinkTo(kafkaSink(config)).name(KAFKA_SINK_NAME).uid(KAFKA_SINK_NAME);
            LOG.info("审计指标 Kafka Sink 已启用，主题={}", metricsTopic(config));
        }
        if (sink.getMysql() != null && sink.getMysql().isEnabled()) {
            metrics.addSink(mysqlSink(config)).name(MYSQL_SINK_NAME).uid(MYSQL_SINK_NAME);
            LOG.info("审计指标 MySQL Sink 已启用，连接={}", sink.getMysql().getJdbcUrl());
        }
    }

    /**
     * 构建指标 Kafka Sink。
     *
     * @param config 作业配置
     * @return Kafka Sink
     */
    public static KafkaSink<AuditMetrics> kafkaSink(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaSinkConfig kafka = sinkConfig(config).getKafka();
        String bootstrapServers = kafka == null || isBlank(kafka.getBootstrapServers())
                ? "localhost:9092" : kafka.getBootstrapServers();
        return KafkaSink.<AuditMetrics>builder()
                .setBootstrapServers(bootstrapServers)
                .setRecordSerializer(KafkaRecordSerializationSchema.<AuditMetrics>builder()
                        .setTopic(metricsTopic(config))
                        .setValueSerializationSchema(JsonSerializers.json())
                        .build())
                .setDeliveryGuarantee(DeliveryGuarantee.AT_LEAST_ONCE)
                .build();
    }

    /**
     * 构建指标 MySQL Sink。
     *
     * @param config 作业配置
     * @return MySQL Sink
     */
    public static SinkFunction<AuditMetrics> mysqlSink(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.MySqlConfig mysql = sinkConfig(config).getMysql();
        return new MySqlMetricsSink(mysql.getJdbcUrl(), mysql.getUsername(), mysql.getPassword(),
                mysql.getTables());
    }

    /**
     * 读取指标主题名。
     *
     * @param config 作业配置
     * @return 指标主题
     */
    public static String metricsTopic(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaSinkConfig kafka = sinkConfig(config).getKafka();
        if (kafka == null || kafka.getTopics() == null || isBlank(kafka.getTopics().getMetrics())) {
            return DEFAULT_METRICS_TOPIC;
        }
        return kafka.getTopics().getMetrics();
    }

    /**
     * 按窗口粒度选择落库表。
     *
     * @param window 窗口名称
     * @param tables 配置的可用表列表
     * @return 目标表名
     */
    public static String tableForWindow(String window, List<String> tables) {
        String normalized = window == null ? "" : window.trim().toLowerCase(Locale.ROOT);
        String keyword;
        if (normalized.contains("day") || normalized.contains("hour") || normalized.contains("h")) {
            keyword = "hour";
        } else if (normalized.contains("min") || normalized.contains("m")) {
            keyword = "min";
        } else {
            keyword = "10s";
        }
        if (tables != null) {
            for (String table : tables) {
                if (table != null && table.toLowerCase(Locale.ROOT).contains(keyword)) {
                    return table;
                }
            }
            for (String table : tables) {
                if (table != null) {
                    return table;
                }
            }
        }
        return DEFAULT_METRICS_TABLE;
    }

    /**
     * 提取 Sink 配置。
     *
     * @param config 作业配置
     * @return Sink 配置
     */
    private static AuditAnalyticsConfig.SinkConfig sinkConfig(AuditAnalyticsConfig config) {
        if (config == null || config.getFlink() == null || config.getFlink().getAudit() == null) {
            throw new IllegalArgumentException("配置缺少 flink.audit 节点");
        }
        AuditAnalyticsConfig.SinkConfig sink = config.getFlink().getAudit().getSink();
        return sink == null ? new AuditAnalyticsConfig.SinkConfig() : sink;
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
