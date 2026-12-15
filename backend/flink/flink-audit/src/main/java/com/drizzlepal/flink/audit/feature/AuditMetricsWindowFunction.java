package com.drizzlepal.flink.audit.feature;

import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import org.apache.flink.streaming.api.functions.windowing.ProcessWindowFunction;
import org.apache.flink.streaming.api.windowing.windows.TimeWindow;
import org.apache.flink.util.Collector;

import java.util.ArrayList;
import java.util.List;

/**
 * 窗口指标输出算子。
 *
 * <p>在每个时间窗口触发时收集窗口内全部事件，交由 {@link MetricsCalculator} 计算指标并输出，
 * 输出结果携带窗口名称与窗口结束时间戳，供下游 Kafka/MySQL Sink 按窗口粒度落库。</p>
 */
public class AuditMetricsWindowFunction extends ProcessWindowFunction<AuditEvent, AuditMetrics, String, TimeWindow> {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 窗口名称（如 10s、1min）。 */
    private final String windowName;

    /**
     * 构造函数。
     *
     * @param windowName 窗口名称
     */
    public AuditMetricsWindowFunction(String windowName) {
        this.windowName = windowName;
    }

    /**
     * 窗口触发时计算并输出指标。
     *
     * @param key      分组键（业务模块）
     * @param context  窗口上下文
     * @param elements 窗口内事件
     * @param out      输出收集器
     */
    @Override
    public void process(String key, Context context, Iterable<AuditEvent> elements, Collector<AuditMetrics> out) {
        List<AuditEvent> buffer = new ArrayList<>();
        for (AuditEvent event : elements) {
            buffer.add(event);
        }
        long start = context.window().getStart();
        long end = context.window().getEnd();
        out.collect(MetricsCalculator.compute(windowName, key, start, end, buffer));
    }
}
