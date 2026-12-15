package com.drizzlepal.flink.audit.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 窗口聚合指标模型。
 *
 * <p>由 {@code AuditFeatureEngineering} 按「模块 + 时间窗口」聚合产生，包含 QPS、错误率、唯一用户数
 * 与耗时分位数（P50/P95/P99），并同时以命名指标的形式放入 {@link #metrics}，便于下游仪表盘按名称取值。</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditMetrics implements Serializable {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /** 指标名：窗口 QPS。 */
    public static final String METRIC_QPS = "qps";

    /** 指标名：错误率。 */
    public static final String METRIC_ERROR_RATE = "error_rate";

    /** 指标名：唯一用户数。 */
    public static final String METRIC_UNIQUE_USERS = "unique_users";

    /** 指标名：P50 耗时。 */
    public static final String METRIC_LATENCY_P50 = "latency_p50_ms";

    /** 指标名：P95 耗时。 */
    public static final String METRIC_LATENCY_P95 = "latency_p95_ms";

    /** 指标名：P99 耗时。 */
    public static final String METRIC_LATENCY_P99 = "latency_p99_ms";

    /** 指标名：窗口事件数。 */
    public static final String METRIC_COUNT = "count";

    /** 指标名：窗口错误数。 */
    public static final String METRIC_ERROR_COUNT = "error_count";

    /** 窗口名称（如 10s、1min、5min、1hour）。 */
    private String window;

    /** 业务模块。 */
    private String module;

    /** 命名指标集合。 */
    private Map<String, Double> metrics = new LinkedHashMap<>();

    /** 窗口内事件总数。 */
    private long count;

    /** 窗口内错误事件数。 */
    private long errorCount;

    /** 窗口内唯一用户数。 */
    private long uniqueUsers;

    /** P50 耗时（毫秒）。 */
    private double p50LatencyMs;

    /** P95 耗时（毫秒）。 */
    private double p95LatencyMs;

    /** P99 耗时（毫秒）。 */
    private double p99LatencyMs;

    /** 指标时间戳（毫秒），取窗口结束时间。 */
    private long tsMs;

    /**
     * 构造空指标对象，供反序列化与 Flink POJO 类型推断使用。
     */
    public AuditMetrics() {
    }

    /**
     * 读取窗口名称。
     *
     * @return 窗口名称
     */
    public String getWindow() {
        return window;
    }

    /**
     * 设置窗口名称。
     *
     * @param window 窗口名称
     */
    public void setWindow(String window) {
        this.window = window;
    }

    /**
     * 读取业务模块。
     *
     * @return 业务模块
     */
    public String getModule() {
        return module;
    }

    /**
     * 设置业务模块。
     *
     * @param module 业务模块
     */
    public void setModule(String module) {
        this.module = module;
    }

    /**
     * 读取命名指标集合。
     *
     * @return 命名指标集合
     */
    public Map<String, Double> getMetrics() {
        return metrics;
    }

    /**
     * 设置命名指标集合。
     *
     * @param metrics 命名指标集合
     */
    public void setMetrics(Map<String, Double> metrics) {
        this.metrics = metrics;
    }

    /**
     * 读取单个命名指标。
     *
     * @param name 指标名称
     * @return 指标值，不存在时返回 {@code 0}
     */
    public double getMetric(String name) {
        Double value = metrics == null ? null : metrics.get(name);
        return value == null ? 0D : value;
    }

    /**
     * 写入单个命名指标。
     *
     * @param name  指标名称
     * @param value 指标值
     */
    public void putMetric(String name, double value) {
        if (metrics == null) {
            metrics = new LinkedHashMap<>();
        }
        metrics.put(name, value);
    }

    /**
     * 读取窗口内事件总数。
     *
     * @return 事件总数
     */
    public long getCount() {
        return count;
    }

    /**
     * 设置窗口内事件总数。
     *
     * @param count 事件总数
     */
    public void setCount(long count) {
        this.count = count;
    }

    /**
     * 读取窗口内错误事件数。
     *
     * @return 错误事件数
     */
    public long getErrorCount() {
        return errorCount;
    }

    /**
     * 设置窗口内错误事件数。
     *
     * @param errorCount 错误事件数
     */
    public void setErrorCount(long errorCount) {
        this.errorCount = errorCount;
    }

    /**
     * 读取窗口内唯一用户数。
     *
     * @return 唯一用户数
     */
    public long getUniqueUsers() {
        return uniqueUsers;
    }

    /**
     * 设置窗口内唯一用户数。
     *
     * @param uniqueUsers 唯一用户数
     */
    public void setUniqueUsers(long uniqueUsers) {
        this.uniqueUsers = uniqueUsers;
    }

    /**
     * 读取 P50 耗时。
     *
     * @return P50 耗时（毫秒）
     */
    public double getP50LatencyMs() {
        return p50LatencyMs;
    }

    /**
     * 设置 P50 耗时。
     *
     * @param p50LatencyMs P50 耗时（毫秒）
     */
    public void setP50LatencyMs(double p50LatencyMs) {
        this.p50LatencyMs = p50LatencyMs;
    }

    /**
     * 读取 P95 耗时。
     *
     * @return P95 耗时（毫秒）
     */
    public double getP95LatencyMs() {
        return p95LatencyMs;
    }

    /**
     * 设置 P95 耗时。
     *
     * @param p95LatencyMs P95 耗时（毫秒）
     */
    public void setP95LatencyMs(double p95LatencyMs) {
        this.p95LatencyMs = p95LatencyMs;
    }

    /**
     * 读取 P99 耗时。
     *
     * @return P99 耗时（毫秒）
     */
    public double getP99LatencyMs() {
        return p99LatencyMs;
    }

    /**
     * 设置 P99 耗时。
     *
     * @param p99LatencyMs P99 耗时（毫秒）
     */
    public void setP99LatencyMs(double p99LatencyMs) {
        this.p99LatencyMs = p99LatencyMs;
    }

    /**
     * 读取指标时间戳。
     *
     * @return 指标时间戳（毫秒）
     */
    public long getTsMs() {
        return tsMs;
    }

    /**
     * 设置指标时间戳。
     *
     * @param tsMs 指标时间戳（毫秒）
     */
    public void setTsMs(long tsMs) {
        this.tsMs = tsMs;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof AuditMetrics)) {
            return false;
        }
        AuditMetrics that = (AuditMetrics) other;
        return count == that.count
                && errorCount == that.errorCount
                && uniqueUsers == that.uniqueUsers
                && Double.compare(p50LatencyMs, that.p50LatencyMs) == 0
                && Double.compare(p95LatencyMs, that.p95LatencyMs) == 0
                && Double.compare(p99LatencyMs, that.p99LatencyMs) == 0
                && tsMs == that.tsMs
                && Objects.equals(window, that.window)
                && Objects.equals(module, that.module)
                && Objects.equals(metrics, that.metrics);
    }

    @Override
    public int hashCode() {
        return Objects.hash(window, module, metrics, count, errorCount, uniqueUsers,
                p50LatencyMs, p95LatencyMs, p99LatencyMs, tsMs);
    }

    @Override
    public String toString() {
        return "AuditMetrics{window='" + window + "', module='" + module + "', count=" + count
                + ", errorCount=" + errorCount + ", uniqueUsers=" + uniqueUsers
                + ", p50=" + p50LatencyMs + ", p95=" + p95LatencyMs + ", p99=" + p99LatencyMs
                + ", tsMs=" + tsMs + '}';
    }
}
