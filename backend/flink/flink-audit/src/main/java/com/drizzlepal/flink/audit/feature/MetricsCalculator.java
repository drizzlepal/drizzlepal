package com.drizzlepal.flink.audit.feature;

import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 窗口指标计算器。
 *
 * <p>把同一「模块 + 窗口」内的全部审计事件折算成 {@link AuditMetrics}：
 * 事件总数、错误数、唯一用户数、QPS、错误率以及耗时的 P50/P95/P99。
 * 计算过程不依赖 Flink 运行时，可被窗口算子调用，也可被单元测试直接调用。</p>
 */
public final class MetricsCalculator {

    /**
     * 工具类禁止实例化。
     */
    private MetricsCalculator() {
    }

    /**
     * 计算窗口指标。
     *
     * @param windowName    窗口名称
     * @param module        业务模块
     * @param windowStartMs 窗口起始时间戳
     * @param windowEndMs   窗口结束时间戳
     * @param events        窗口内事件集合
     * @return 窗口指标
     */
    public static AuditMetrics compute(String windowName, String module, long windowStartMs, long windowEndMs,
                                       Collection<AuditEvent> events) {
        long count = 0L;
        long errorCount = 0L;
        Set<String> users = new HashSet<>();
        List<Long> latencies = new ArrayList<>();
        if (events != null) {
            for (AuditEvent event : events) {
                if (event == null) {
                    continue;
                }
                count++;
                if (isError(event)) {
                    errorCount++;
                }
                if (event.getUserId() != null && !event.getUserId().trim().isEmpty()) {
                    users.add(event.getUserId());
                }
                if (event.getLatencyMs() > 0L) {
                    latencies.add(event.getLatencyMs());
                }
            }
        }
        double[] percentiles = LatencyStats.p50p95p99(latencies);
        long windowMillis = Math.max(1L, windowEndMs - windowStartMs);
        double windowSeconds = windowMillis / 1000D;
        AuditMetrics metrics = new AuditMetrics();
        metrics.setWindow(windowName);
        metrics.setModule(module);
        metrics.setCount(count);
        metrics.setErrorCount(errorCount);
        metrics.setUniqueUsers(users.size());
        metrics.setP50LatencyMs(percentiles[0]);
        metrics.setP95LatencyMs(percentiles[1]);
        metrics.setP99LatencyMs(percentiles[2]);
        metrics.setTsMs(windowEndMs);
        metrics.putMetric(AuditMetrics.METRIC_COUNT, count);
        metrics.putMetric(AuditMetrics.METRIC_ERROR_COUNT, errorCount);
        metrics.putMetric(AuditMetrics.METRIC_QPS, count / windowSeconds);
        metrics.putMetric(AuditMetrics.METRIC_ERROR_RATE, count == 0L ? 0D : (double) errorCount / count);
        metrics.putMetric(AuditMetrics.METRIC_UNIQUE_USERS, users.size());
        metrics.putMetric(AuditMetrics.METRIC_LATENCY_P50, percentiles[0]);
        metrics.putMetric(AuditMetrics.METRIC_LATENCY_P95, percentiles[1]);
        metrics.putMetric(AuditMetrics.METRIC_LATENCY_P99, percentiles[2]);
        return metrics;
    }

    /**
     * 判断事件是否计入错误数：显式失败或处于错误级别。
     *
     * @param event 审计事件
     * @return 错误事件返回 {@code true}
     */
    public static boolean isError(AuditEvent event) {
        return !event.isSuccess() || event.isErrorLevel();
    }
}
