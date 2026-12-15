package com.drizzlepal.flink.audit.sink;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.model.AuditAlert;

import org.apache.flink.api.common.state.ValueState;
import org.apache.flink.api.common.state.ValueStateDescriptor;
import org.apache.flink.api.common.typeinfo.Types;
import org.apache.flink.configuration.Configuration;
import org.apache.flink.connector.base.DeliveryGuarantee;
import org.apache.flink.connector.kafka.sink.KafkaRecordSerializationSchema;
import org.apache.flink.connector.kafka.sink.KafkaSink;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.functions.KeyedProcessFunction;
import org.apache.flink.util.Collector;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 实时告警 Sink。
 *
 * <p>告警在写入 Kafka 之前先经过「(告警类型 + 资源 ID) 去重」算子：
 * 以 {@code alerts.deduplication.window-minutes} 为滑动去重窗口，窗口内的重复告警只保留第一条，
 * 避免同一模块的持续错误刷屏告警通道。去重状态使用 Flink 键控状态存储，
 * 支持作业重启后继续生效（不依赖进程内缓存）。</p>
 */
public final class AlertsSink {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(AlertsSink.class);

    /** 默认告警主题。 */
    public static final String DEFAULT_ALERTS_TOPIC = "drizzlepal.audit.alerts";

    /** 告警去重算子名称。 */
    public static final String DEDUP_NAME = "audit-alert-dedup";

    /** 告警 Kafka Sink 算子名称。 */
    public static final String KAFKA_SINK_NAME = "audit-alerts-kafka-sink";

    /** 默认去重窗口（分钟）。 */
    public static final int DEFAULT_DEDUP_MINUTES = 15;

    /**
     * 工具类禁止实例化。
     */
    private AlertsSink() {
    }

    /**
     * 告警去重后写入所有已启用的下游。
     *
     * @param alerts 告警流
     * @param config 作业配置
     */
    public static void create(DataStream<AuditAlert> alerts, AuditAnalyticsConfig config) {
        DataStream<AuditAlert> deduplicated = deduplicate(alerts, config);
        AuditAnalyticsConfig.KafkaSinkConfig kafka = sinkConfig(config).getKafka();
        if (kafka != null && kafka.isEnabled()) {
            deduplicated.sinkTo(kafkaSink(config)).name(KAFKA_SINK_NAME).uid(KAFKA_SINK_NAME);
            LOG.info("审计告警 Kafka Sink 已启用，主题={}", alertsTopic(config));
        } else {
            LOG.warn("审计告警 Kafka Sink 未启用，告警仅输出到日志，通道配置={}",
                    channels(config));
        }
    }

    /**
     * 按 (alert_type, resource_id) 做窗口去重。
     *
     * @param alerts 告警流
     * @param config 作业配置
     * @return 去重后的告警流
     */
    public static DataStream<AuditAlert> deduplicate(DataStream<AuditAlert> alerts, AuditAnalyticsConfig config) {
        long windowMs = dedupWindowMinutes(config) * 60000L;
        return alerts
                .filter(alert -> alert != null)
                .name("audit-alert-filter")
                .uid("audit-alert-filter")
                .keyBy(AuditAlert::dedupKey)
                .process(new DeduplicationFunction(windowMs))
                .name(DEDUP_NAME)
                .uid(DEDUP_NAME);
    }

    /**
     * 构建告警 Kafka Sink。
     *
     * @param config 作业配置
     * @return Kafka Sink
     */
    public static KafkaSink<AuditAlert> kafkaSink(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaSinkConfig kafka = sinkConfig(config).getKafka();
        String bootstrapServers = kafka == null || isBlank(kafka.getBootstrapServers())
                ? "localhost:9092" : kafka.getBootstrapServers();
        return KafkaSink.<AuditAlert>builder()
                .setBootstrapServers(bootstrapServers)
                .setRecordSerializer(KafkaRecordSerializationSchema.<AuditAlert>builder()
                        .setTopic(alertsTopic(config))
                        .setValueSerializationSchema(JsonSerializers.json())
                        .build())
                .setDeliveryGuarantee(DeliveryGuarantee.AT_LEAST_ONCE)
                .build();
    }

    /**
     * 读取告警主题名。
     *
     * @param config 作业配置
     * @return 告警主题
     */
    public static String alertsTopic(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.KafkaSinkConfig kafka = sinkConfig(config).getKafka();
        if (kafka == null || kafka.getTopics() == null || isBlank(kafka.getTopics().getAlerts())) {
            return DEFAULT_ALERTS_TOPIC;
        }
        return kafka.getTopics().getAlerts();
    }

    /**
     * 读取去重窗口（分钟）。
     *
     * @param config 作业配置
     * @return 去重窗口（分钟）
     */
    public static int dedupWindowMinutes(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.AlertsConfig alerts = config.getFlink().getAudit().getAlerts();
        if (alerts == null || alerts.getDeduplication() == null
                || alerts.getDeduplication().getWindowMinutes() <= 0) {
            return DEFAULT_DEDUP_MINUTES;
        }
        return alerts.getDeduplication().getWindowMinutes();
    }

    /**
     * 描述已启用的告警通道，便于健康检查输出。
     *
     * @param config 作业配置
     * @return 通道描述
     */
    public static String channels(AuditAnalyticsConfig config) {
        AuditAnalyticsConfig.AlertsConfig alerts = config.getFlink().getAudit().getAlerts();
        if (alerts == null || alerts.getChannels() == null || alerts.getChannels().isEmpty()) {
            return "[]";
        }
        StringBuilder builder = new StringBuilder("[");
        for (AuditAnalyticsConfig.AlertChannelConfig channel : alerts.getChannels()) {
            if (builder.length() > 1) {
                builder.append(", ");
            }
            builder.append(channel.getType()).append(':').append(channel.isEnabled());
        }
        return builder.append(']').toString();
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

    /**
     * 告警去重算子：同一去重键在窗口内只放行第一条告警。
     */
    public static class DeduplicationFunction extends KeyedProcessFunction<String, AuditAlert, AuditAlert> {

        /** 序列化版本号。 */
        private static final long serialVersionUID = 1L;

        /** 去重窗口（毫秒）。 */
        private final long windowMs;

        /** 最近一次放行告警的时间戳。 */
        private transient ValueState<Long> lastEmittedTs;

        /**
         * 构造函数。
         *
         * @param windowMs 去重窗口（毫秒）
         */
        public DeduplicationFunction(long windowMs) {
            this.windowMs = Math.max(1L, windowMs);
        }

        /**
         * 注册去重状态。
         *
         * @param parameters 算子配置
         */
        @Override
        public void open(Configuration parameters) {
            lastEmittedTs = getRuntimeContext().getState(
                    new ValueStateDescriptor<>("audit-alert-last-emitted", Types.LONG));
        }

        /**
         * 按去重窗口过滤重复告警。
         *
         * @param alert 告警
         * @param ctx   算子上下文
         * @param out   输出收集器
         * @throws Exception 状态访问失败时抛出
         */
        @Override
        public void processElement(AuditAlert alert, Context ctx, Collector<AuditAlert> out) throws Exception {
            long eventTs = alert.getTsMs() > 0L ? alert.getTsMs() : ctx.timerService().currentProcessingTime();
            Long last = lastEmittedTs.value();
            if (last != null && eventTs - last < windowMs) {
                return;
            }
            lastEmittedTs.update(eventTs);
            out.collect(alert);
        }
    }
}
