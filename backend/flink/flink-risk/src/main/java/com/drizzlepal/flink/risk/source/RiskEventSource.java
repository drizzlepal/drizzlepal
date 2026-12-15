package com.drizzlepal.flink.risk.source;

import com.drizzlepal.flink.risk.config.ConfigPlaceholders;
import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.api.common.serialization.SimpleStringSchema;
import org.apache.flink.connector.kafka.source.KafkaSource;
import org.apache.flink.connector.kafka.source.enumerator.initializer.OffsetsInitializer;
import org.apache.flink.streaming.api.datastream.DataStreamSource;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.kafka.clients.consumer.OffsetResetStrategy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 风控事件 Kafka 源：多主题消费（风控事件流 / 操作审计 / 登录日志），统一输出原始 JSON 报文。
 *
 * <p>消费位点策略为 {@code committedOffsets(EARLIEST)}：首次启动（无提交位点）从最早位点恢复，
 * 已提交位点则严格续跑，保证风控判定不丢事件。
 */
public final class RiskEventSource {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(RiskEventSource.class);

    /** Kafka 源算子名称。 */
    public static final String SOURCE_NAME = "risk-event-source";

    private RiskEventSource() {
    }

    /**
     * 创建风控事件源。
     *
     * @param env    Flink 执行环境
     * @param config 风控引擎配置
     * @return 原始 JSON 报文字符流
     */
    public static DataStreamSource<String> create(StreamExecutionEnvironment env, RiskEngineConfig config) {
        RiskEngineConfig.RiskConfig risk = config.getFlink().getRisk();
        if (risk == null || risk.getKafka() == null) {
            throw new IllegalArgumentException("配置缺少 flink.risk.kafka 节点，无法创建风控事件源");
        }
        RiskEngineConfig.KafkaConfig kafka = risk.getKafka();
        String bootstrapServers = ConfigPlaceholders.resolve(kafka.getBootstrapServers());
        List<String> topics = kafka.getTopics();
        LOG.info("风控事件源启动：bootstrapServers={}, groupId={}, topics={}",
                bootstrapServers, kafka.getConsumerGroup(), topics);
        KafkaSource<String> source = KafkaSource.<String>builder()
                .setBootstrapServers(bootstrapServers)
                .setTopics(topics)
                .setGroupId(kafka.getConsumerGroup())
                .setStartingOffsets(OffsetsInitializer.committedOffsets(OffsetResetStrategy.EARLIEST))
                .setValueOnlyDeserializer(new SimpleStringSchema())
                .build();
        return env.fromSource(source, WatermarkStrategy.noWatermarks(), SOURCE_NAME);
    }
}
