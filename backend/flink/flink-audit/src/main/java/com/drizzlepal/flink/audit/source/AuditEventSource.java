package com.drizzlepal.flink.audit.source;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;

import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.typeinfo.TypeInformation;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.connector.kafka.source.reader.deserializer.KafkaRecordDeserializationSchema;
import org.apache.flink.streaming.api.datastream.DataStreamSource;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.util.Collector;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

/**
 * 审计事件 Kafka 数据源。
 *
 * <p>按配置同时消费四类审计主题（操作审计、认证审计、运行日志、风控事件），
 * 起始位点使用「已提交位点优先、无位点回退最早」，保证作业重启后不丢数据、
 * 新消费组也能回溯历史审计事件。报文以原始 JSON 字符串形式进入下游归一化算子。</p>
 *
 * <p>由于统一以字符串输出，来源主题不在流内传递；下游 {@code AuditEventParser}
 * 会优先使用报文中的 {@code category} 字段，缺失时按动作/级别启发式推断，
 * 也可通过 {@code AuditEventParser.parse(json, topicHint)} 的重载显式指定主题。</p>
 */
public final class AuditEventSource {

    /** 数据源算子名称。 */
    public static final String SOURCE_NAME = "audit-kafka-source";

    /** 未配置主题时的兜底主题。 */
    private static final List<String> DEFAULT_TOPICS = List.of(
            "drizzlepal.audit.operation",
            "drizzlepal.audit.auth",
            "drizzlepal.audit.runtime",
            "drizzlepal.risk.events"
    );

    /**
     * 工具类禁止实例化。
     */
    private AuditEventSource() {
    }

    /**
     * 创建审计事件 Kafka 源。
     *
     * @param env    流执行环境
     * @param config 作业配置
     * @return 原始 JSON 报文流
     */
    public static DataStreamSource<String> create(StreamExecutionEnvironment env, AuditAnalyticsConfig config) {
        DataStreamSource<String> stream = env.fromSource(buildSource(config),
                WatermarkStrategy.noWatermarks(), SOURCE_NAME);
        stream.uid(SOURCE_NAME);
        return stream;
    }

    /**
     * 构建 KafkaSource 实例，便于测试与复用。
     *
     * @param config 作业配置
     * @return Kafka 源
     */
    public static KafkaSource<String> buildSource(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaConfig kafka = auditConfig(config).getKafka();
        String bootstrapServers = kafka == null || isBlank(kafka.getBootstrapServers())
                ? "localhost:9092" : kafka.getBootstrapServers();
        String consumerGroup = kafka == null || isBlank(kafka.getConsumerGroup())
                ? "flink-audit-analytics" : kafka.getConsumerGroup();
        Properties properties = new Properties();
        properties.setProperty("enable.auto.commit", "false");
        properties.setProperty("isolation.level", "read_committed");
        return KafkaSource.<String>builder()
                .setBootstrapServers(bootstrapServers)
                .setGroupId(consumerGroup)
                .setTopics(topics(config))
                .setStartingOffsets(OffsetsInitializer.committedOffsets(OffsetResetStrategy.EARLIEST))
                .setDeserializer(rawJsonDeserializer())
                .setProperties(properties)
                .build();
    }

    /**
     * 解析消费主题列表。
     *
     * @param config 作业配置
     * @return 主题列表
     */
    public static List<String> topics(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaConfig kafka = auditConfig(config).getKafka();
        if (kafka == null || kafka.getTopics() == null || kafka.getTopics().isEmpty()) {
            return DEFAULT_TOPICS;
        }
        return kafka.getTopics();
    }

    /**
     * 构造「只取消息体、输出原始 JSON 字符串」的反序列化器。
     *
     * @return Kafka 记录反序列化器
     */
    public static KafkaRecordDeserializationSchema<String> rawJsonDeserializer() {
        return new KafkaRecordDeserializationSchema<String>() {

            /** 序列化版本号。 */
            private static final long serialVersionUID = 1L;

            @Override
            public void deserialize(ConsumerRecord<byte[], byte[]> record, Collector<String> out)
                    throws IOException {
                byte[] payload = record.value();
                if (payload == null || payload.length == 0) {
                    return;
                }
                out.collect(new String(payload, java.nio.charset.StandardCharsets.UTF_8));
            }

            @Override
            public TypeInformation<String> getProducedType() {
                return TypeInformation.of(String.class);
            }
        };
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
