package com.drizzlepal.flink.cdc.sink;

import com.drizzlepal.flink.cdc.config.CdcPipelineConfig;
import com.drizzlepal.flink.cdc.model.CdcRecord;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Kafka Sink 工厂。
 *
 * <p>
 * 把 {@link CdcRecord} 序列化为 JSON 写入主题 {@code topic-prefix.schema.table}（点分隔：主题前缀 / schema / 表名），投递语义由
 * {@code flink.sink.kafka.sink.delivery-guarantee} 决定（exactly-once 走 Kafka 事务 + 两阶段提交）。
 * </p>
 */
public final class KafkaSinkFactory {

    /** Sink 算子名称。 */
    public static final String SINK_NAME = "kafka-cdc-sink";

    /** 无法解析 schema 时使用的兜底值。 */
    public static final String DEFAULT_SCHEMA = "public";

    /** 事务 ID 前缀。 */
    public static final String TRANSACTIONAL_ID_PREFIX = "drizzlepal-cdc-";

    /** JSON 序列化器（线程安全）。 */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** 工具类禁止实例化。 */
    private KafkaSinkFactory() {
    }

    /**
     * 创建 Kafka Sink。
     *
     * @param config
     *        Kafka 写入配置
     * @return Kafka Sink（构建阶段不建立连接）
     */
    public static org.apache.flink.connector.kafka.sink.KafkaSink<CdcRecord> create(
            CdcPipelineConfig.KafkaConfig config) {
        CdcPipelineConfig.KafkaSinkConfig sink = config.getSink() == null
                ? new CdcPipelineConfig.KafkaSinkConfig() : config.getSink();
        org.apache.flink.connector.kafka.sink.KafkaSinkBuilder<CdcRecord> builder =
                org.apache.flink.connector.kafka.sink.KafkaSink.<CdcRecord>builder()
                        .setBootstrapServers(config.getBootstrapServers())
                        .setRecordSerializer(new CdcRecordSerializationSchema(config.getTopicPrefix()))
                        .setDeliveryGuarantee(deliveryGuarantee(sink.getDeliveryGuarantee()));
        if (org.apache.flink.connector.base.DeliveryGuarantee.EXACTLY_ONCE
                .equals(deliveryGuarantee(sink.getDeliveryGuarantee()))) {
            builder.setTransactionalIdPrefix(TRANSACTIONAL_ID_PREFIX + config.getTopicPrefix());
        }
        return builder.build();
    }

    /**
     * 计算记录对应的主题名：{@code topic-prefix.schema.table}（点分隔：主题前缀 / schema / 表名）。
     *
     * @param config
     *        Kafka 写入配置
     * @param record
     *        变更记录
     * @return 主题名
     */
    public static String topicFor(CdcPipelineConfig.KafkaConfig config, CdcRecord record) {
        String table = record == null || record.getTable() == null ? "unknown" : record.getTable();
        return config.getTopicPrefix() + "." + schemaOf(record) + "." + table;
    }

    /**
     * 从来源标识中解析 schema 名。
     *
     * @param record
     *        变更记录
     * @return schema 名；无法解析时返回 {@link #DEFAULT_SCHEMA}
     */
    public static String schemaOf(CdcRecord record) {
        String source = record == null ? null : record.getSource();
        if (source == null || source.isBlank()) {
            return DEFAULT_SCHEMA;
        }
        String[] parts = source.split("\\.");
        if (parts.length >= 3) {
            return parts[1];
        }
        if (parts.length == 2) {
            return parts[0];
        }
        return DEFAULT_SCHEMA;
    }

    /**
     * 解析投递语义配置。
     *
     * @param value
     *        配置值
     * @return Flink 投递语义
     */
    public static org.apache.flink.connector.base.DeliveryGuarantee deliveryGuarantee(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase().replace('_', '-');
        switch (normalized) {
            case "exactly-once":
                return org.apache.flink.connector.base.DeliveryGuarantee.EXACTLY_ONCE;
            case "at-least-once":
                return org.apache.flink.connector.base.DeliveryGuarantee.AT_LEAST_ONCE;
            case "none":
            case "":
                return org.apache.flink.connector.base.DeliveryGuarantee.NONE;
            default:
                throw new IllegalArgumentException("不支持的 kafka delivery-guarantee：" + value);
        }
    }

    /**
     * 按记录动态决定主题的序列化器。
     */
    private static final class CdcRecordSerializationSchema
            implements org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema<CdcRecord> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 主题前缀。 */
        private final String topicPrefix;

        /** 构造序列化器。 */
        CdcRecordSerializationSchema(String topicPrefix) {
            this.topicPrefix = topicPrefix;
        }

        /**
         * 序列化为 Kafka 记录。
         *
         * @param record
         *        变更记录
         * @param context
         *        Sink 上下文
         * @param timestamp
         *        记录时间戳
         * @return Kafka 生产者记录
         */
        @Override
        public org.apache.kafka.clients.producer.ProducerRecord<byte[], byte[]> serialize(CdcRecord record,
                org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema.KafkaSinkContext context,
                Long timestamp) {
            String topic = topicPrefix + "." + schemaOf(record) + "." + record.getTable();
            byte[] value;
            try {
                value = MAPPER.writeValueAsBytes(record);
            } catch (JsonProcessingException e) {
                throw new IllegalArgumentException("CDC 记录序列化失败：" + record, e);
            }
            return new org.apache.kafka.clients.producer.ProducerRecord<>(topic, null, timestamp, null, value);
        }
    }
}
