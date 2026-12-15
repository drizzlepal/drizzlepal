package com.drizzlepal.flink.audit.feature;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import org.apache.flink.api.common.eventtime.WatermarkStrategy;
import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.windowing.assigners.SlidingEventTimeWindows;
import org.apache.flink.streaming.api.windowing.assigners.TumblingEventTimeWindows;
import org.apache.flink.streaming.api.windowing.assigners.WindowAssigner;
import org.apache.flink.streaming.api.windowing.time.Time;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 审计事件实时特征工程。
 *
 * <p>按配置中的多粒度窗口（默认 10s/1min/5min/15min/1h/1d）对归一化后的审计事件做
 * 「keyBy 模块 → 事件时间窗口 → 窗口函数」的真实聚合，输出 QPS、错误率、唯一用户数
 * 与 P50/P95/P99 耗时等 {@link AuditMetrics}。</p>
 *
 * <p>窗口大小为滑动步长相等时退化为滚动窗口（{@link TumblingEventTimeWindows}），
 * 否则使用滑动窗口（{@link SlidingEventTimeWindows}）；水位线由事件时间戳 {@code tsMs} 生成，
 * 允许 5 秒乱序并开启 30 秒空闲并行度探测。</p>
 */
public final class AuditFeatureEngineering {

    /** 日志记录器。 */
    private static final Logger LOG = LoggerFactory.getLogger(AuditFeatureEngineering.class);

    /** 水位线允许的最大乱序时间。 */
    public static final Duration MAX_OUT_OF_ORDERNESS = Duration.ofSeconds(5);

    /** 空闲数据源探测时间。 */
    public static final Duration IDLENESS_TIMEOUT = Duration.ofSeconds(30);

    /** 配置缺失窗口时的兜底窗口定义：名称, 大小毫秒, 滑动毫秒。 */
    private static final long[][] DEFAULT_WINDOWS = {
        {10000L, 10000L},
        {60000L, 60000L},
        {300000L, 60000L},
        {3600000L, 900000L}
    };

    /** 配置缺失窗口时的兜底窗口名称。 */
    private static final String[] DEFAULT_WINDOW_NAMES = {"10s", "1min", "5min", "1hour"};

    /**
     * 工具类禁止实例化。
     */
    private AuditFeatureEngineering() {
    }

    /**
     * 为事件流补充分配事件时间戳与水位线。
     *
     * @param events 审计事件流
     * @return 带时间戳与水位线的事件流
     */
    public static DataStream<AuditEvent> withEventTime(DataStream<AuditEvent> events) {
        return events
                .filter(event -> event != null)
                .name("audit-event-filter")
                .uid("audit-event-filter")
                .assignTimestampsAndWatermarks(
                        WatermarkStrategy.<AuditEvent>forBoundedOutOfOrderness(MAX_OUT_OF_ORDERNESS)
                                .withTimestampAssigner((event, timestamp) ->
                                        event.getTsMs() > 0L ? event.getTsMs() : timestamp)
                                .withIdleness(IDLENESS_TIMEOUT))
                .name("audit-event-watermarks")
                .uid("audit-event-watermarks");
    }

    /**
     * 构建多窗口指标聚合链路。
     *
     * @param events 审计事件流
     * @param config 作业配置
     * @return 合并后的指标流
     */
    public static DataStream<AuditMetrics> enrich(DataStream<AuditEvent> events, AuditAnalyticsConfig config) {
        DataStream<AuditEvent> timed = withEventTime(events);
        List<DataStream<AuditMetrics>> streams = new ArrayList<>();
        for (WindowDefinition definition : windowDefinitions(config)) {
            WindowAssigner<Object, TimeWindow> assigner = definition.sizeMs == definition.slideMs
                    ? TumblingEventTimeWindows.of(Time.milliseconds(definition.sizeMs))
                    : SlidingEventTimeWindows.of(Time.milliseconds(definition.sizeMs),
                            Time.milliseconds(definition.slideMs));
            DataStream<AuditMetrics> metrics = timed
                    .keyBy(AuditEvent::getModule)
                    .window(assigner)
                    .process(new AuditMetricsWindowFunction(definition.name))
                    .name("audit-metrics-" + definition.name)
                    .uid("audit-metrics-" + definition.name);
            streams.add(metrics);
        }
        return union(streams);
    }

    /**
     * 合并多个指标流。
     *
     * @param streams 指标流列表
     * @return 合并后的指标流
     */
    static DataStream<AuditMetrics> union(List<DataStream<AuditMetrics>> streams) {
        if (streams == null || streams.isEmpty()) {
            throw new IllegalStateException("至少需要配置一个审计聚合窗口");
        }
        DataStream<AuditMetrics> merged = streams.get(0);
        for (int index = 1; index < streams.size(); index++) {
            merged = merged.union(streams.get(index));
        }
        return merged;
    }

    /**
     * 解析配置中的窗口定义，配置缺失时回退到内置默认窗口。
     *
     * @param config 作业配置
     * @return 窗口定义列表
     */
    public static List<WindowDefinition> windowDefinitions(AuditAnalyticsConfig config) {
        List<WindowDefinition> definitions = new ArrayList<>();
        List<AuditAnalyticsConfig.WindowConfig> windows = auditConfig(config).getWindows();
        if (windows != null) {
            for (AuditAnalyticsConfig.WindowConfig window : windows) {
                if (window == null) {
                    continue;
                }
                long size = toMillis(window.getSizeSeconds(), window.getSizeMinutes(), window.getSizeHours(), 0L);
                long slide = toMillis(window.getSlideSeconds(), window.getSlideMinutes(), window.getSlideHours(), 0L);
                if (size <= 0L) {
                    LOG.warn("忽略未配置窗口大小的窗口定义：{}", window.getName());
                    continue;
                }
                long effectiveSlide = slide > 0L ? slide : size;
                String name = window.getName() == null || window.getName().trim().isEmpty()
                        ? size + "ms" : window.getName().trim();
                definitions.add(new WindowDefinition(name, size, effectiveSlide));
            }
        }
        if (definitions.isEmpty()) {
            LOG.warn("配置中未提供有效窗口，回退到内置默认窗口 {}",
                    Arrays.toString(DEFAULT_WINDOW_NAMES));
            for (int index = 0; index < DEFAULT_WINDOWS.length; index++) {
                definitions.add(new WindowDefinition(DEFAULT_WINDOW_NAMES[index],
                        DEFAULT_WINDOWS[index][0], DEFAULT_WINDOWS[index][1]));
            }
        }
        return definitions;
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
     * 把秒/分/时三级配置折算为毫秒。
     *
     * @param seconds 秒数，可为 {@code null}
     * @param minutes 分钟数，可为 {@code null}
     * @param hours   小时数，可为 {@code null}
     * @param fallback 全部为空时的兜底值
     * @return 毫秒值
     */
    static long toMillis(Long seconds, Integer minutes, Integer hours, long fallback) {
        if (seconds != null && seconds > 0L) {
            return seconds * 1000L;
        }
        if (minutes != null && minutes > 0) {
            return minutes * 60000L;
        }
        if (hours != null && hours > 0) {
            return hours * 3600000L;
        }
        return fallback;
    }

    /**
     * 窗口定义：名称、大小与滑动步长（毫秒）。
     */
    public static final class WindowDefinition {

        /** 窗口名称。 */
        public final String name;

        /** 窗口大小（毫秒）。 */
        public final long sizeMs;

        /** 滑动步长（毫秒）。 */
        public final long slideMs;

        /**
         * 构造函数。
         *
         * @param name    窗口名称
         * @param sizeMs  窗口大小（毫秒）
         * @param slideMs 滑动步长（毫秒）
         */
        public WindowDefinition(String name, long sizeMs, long slideMs) {
            this.name = name;
            this.sizeMs = sizeMs;
            this.slideMs = slideMs;
        }

        @Override
        public String toString() {
            return "WindowDefinition{name='" + name + "', sizeMs=" + sizeMs + ", slideMs=" + slideMs + '}';
        }
    }
}
