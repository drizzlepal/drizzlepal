package com.drizzlepal.flink.audit.feature;

import java.util.Arrays;
import java.util.Collection;

/**
 * 耗时分位数计算工具。
 *
 * <p>采用线性插值（与 NumPy 默认的 type-7 分位数一致）：对升序样本容量为 {@code n} 的数据，
 * 分位位置为 {@code (n - 1) * pct}，位于相邻两个样本之间时按小数部分线性插值。
 * 该实现与下游 BI/仪表盘常用的分位数口径一致，且为纯函数，便于单元测试。</p>
 */
public final class LatencyStats {

    /** P50 分位。 */
    public static final double P50 = 0.50D;

    /** P95 分位。 */
    public static final double P95 = 0.95D;

    /** P99 分位。 */
    public static final double P99 = 0.99D;

    /**
     * 工具类禁止实例化。
     */
    private LatencyStats() {
    }

    /**
     * 计算分位数（内部会先对副本排序）。
     *
     * @param values 样本值
     * @param pct    分位点，取值区间 {@code [0, 1]}
     * @return 分位数值；样本为空时返回 {@code 0}
     */
    public static double percentile(long[] values, double pct) {
        if (values == null || values.length == 0) {
            return 0D;
        }
        long[] sorted = Arrays.copyOf(values, values.length);
        Arrays.sort(sorted);
        return percentileSorted(sorted, pct);
    }

    /**
     * 计算分位数（要求入参已升序排列）。
     *
     * @param sortedValues 升序样本值
     * @param pct          分位点，取值区间 {@code [0, 1]}
     * @return 分位数值；样本为空时返回 {@code 0}
     */
    public static double percentileSorted(long[] sortedValues, double pct) {
        if (sortedValues == null || sortedValues.length == 0) {
            return 0D;
        }
        double clamped = Math.max(0D, Math.min(1D, pct));
        int last = sortedValues.length - 1;
        double rank = last * clamped;
        int lower = (int) Math.floor(rank);
        int upper = (int) Math.ceil(rank);
        if (lower == upper) {
            return sortedValues[lower];
        }
        double weight = rank - lower;
        return sortedValues[lower] * (1D - weight) + sortedValues[upper] * weight;
    }

    /**
     * 一次性计算 P50/P95/P99。
     *
     * @param values 样本值
     * @return 长度为 3 的数组，依次为 P50、P95、P99
     */
    public static double[] p50p95p99(long[] values) {
        long[] sorted = values == null ? new long[0] : Arrays.copyOf(values, values.length);
        Arrays.sort(sorted);
        return new double[] {
            percentileSorted(sorted, P50),
            percentileSorted(sorted, P95),
            percentileSorted(sorted, P99)
        };
    }

    /**
     * 一次性计算集合样本的 P50/P95/P99。
     *
     * @param values 样本集合
     * @return 长度为 3 的数组，依次为 P50、P95、P99
     */
    public static double[] p50p95p99(Collection<Long> values) {
        return p50p95p99(toArray(values));
    }

    /**
     * 把耗时集合转换为基本类型数组。
     *
     * @param values 耗时集合
     * @return 基本类型数组；入参为空时返回空数组
     */
    public static long[] toArray(Collection<Long> values) {
        if (values == null || values.isEmpty()) {
            return new long[0];
        }
        long[] array = new long[values.size()];
        int index = 0;
        for (Long value : values) {
            array[index++] = value == null ? 0L : value;
        }
        return array;
    }
}
