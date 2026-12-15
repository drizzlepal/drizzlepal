package com.drizzlepal.flink.risk.sink;

import com.drizzlepal.flink.risk.config.ConfigPlaceholders;
import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.model.RiskDecision;
import com.drizzlepal.flink.risk.parse.RiskEventParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.flink.api.common.serialization.SerializationSchema;
import org.apache.flink.connector.base.DeliveryGuarantee;
import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 风控决策 Kafka 汇：把 {@link RiskDecision} 以 JSON 形式写入决策主题，供风控服务异步消费。
 *
 * <p>投递语义为 {@code EXACTLY_ONCE}：依赖作业检查点（{@code flink.risk.execution.checkpointing}）
 * 完成两阶段提交，保证决策不重不漏。主题默认 {@value #DEFAULT_TOPIC}，
 * 可通过系统属性 {@code risk.decisions.topic} 或环境变量 {@code RISK_DECISIONS_TOPIC} 覆盖。
 */
public final class RiskDecisionSink {

    /** 默认决策主题。 */
    public static final String DEFAULT_TOPIC = "drizzlepal.risk.decisions";

    /** 主题覆盖用的系统属性名。 */
    private static final String TOPIC_PROPERTY = "risk.decisions.topic";

    /** 主题覆盖用的环境变量名。 */
    private static final String TOPIC_ENV = "RISK_DECISIONS_TOPIC";

    /** 事务前缀，保证 Kafka 事务 ID 全局唯一。 */
    private static final String TRANSACTIONAL_ID_PREFIX = "drizzlepal-risk-engine-";

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(RiskDecisionSink.class);

    private RiskDecisionSink() {
    }

    /**
     * 解析决策主题名称：优先系统属性，其次环境变量，最后默认值。
     *
     * @return 决策主题
     */
    public static String topicName() {
        String property = System.getProperty(TOPIC_PROPERTY);
        if (property != null && !property.isBlank()) {
            return property.trim();
        }
        String env = System.getenv(TOPIC_ENV);
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return DEFAULT_TOPIC;
    }

    /**
     * 创建决策 Kafka 汇。
     *
     * @param config 风控引擎配置（复用其中的 Kafka 连接信息）
     * @return Kafka 汇
     */
    public static KafkaSink<RiskDecision> create(RiskEngineConfig config) {
        RiskEngineConfig.RiskConfig risk = config == null || config.getFlink() == null
                ? null : config.getFlink().getRisk();
        RiskEngineConfig.KafkaConfig kafka = risk == null ? null : risk.getKafka();
        if (kafka == null) {
            throw new IllegalArgumentException("配置缺少 flink.risk.kafka 节点，无法创建决策汇");
        }
        String bootstrapServers = ConfigPlaceholders.resolve(kafka.getBootstrapServers());
        String topic = topicName();
        LOG.info("风控决策汇启动：bootstrapServers={}, topic={}, 投递语义={}",
                bootstrapServers, topic, DeliveryGuarantee.EXACTLY_ONCE);
        KafkaRecordSerializationSchema<RiskDecision> serializer = KafkaRecordSerializationSchema
                .<RiskDecision>builder()
                .setTopic(topic)
                .setValueSerializationSchema(new RiskDecisionSerializer())
                .build();
        return KafkaSink.<RiskDecision>builder()
                .setBootstrapServers(bootstrapServers)
                .setRecordSerializer(serializer)
                .setDeliveryGuarantee(DeliveryGuarantee.EXACTLY_ONCE)
                .setTransactionalIdPrefix(TRANSACTIONAL_ID_PREFIX)
                .build();
    }

    /**
     * 决策 JSON 序列化器：复用解析器的 Jackson 配置，保证上下游字段命名一致。
     */
    private static final class RiskDecisionSerializer implements SerializationSchema<RiskDecision> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** Jackson 映射器，open 时初始化（运行时上下文不序列化）。 */
        private transient ObjectMapper mapper;

        @Override
        public void open(InitializationContext context) {
            mapper = RiskEventParser.createMapper();
        }

        @Override
        public byte[] serialize(RiskDecision decision) {
            ObjectMapper objectMapper = mapper == null ? RiskEventParser.mapper() : mapper;
            try {
                return objectMapper.writeValueAsBytes(decision);
            } catch (Exception e) {
                throw new IllegalArgumentException("风控决策序列化失败: " + e.getMessage(), e);
            }
        }
    }
}
