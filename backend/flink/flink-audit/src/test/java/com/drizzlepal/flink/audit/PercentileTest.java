package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.feature.LatencyStats;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link LatencyStats} 单元测试：验证 P50/P95/P99 的线性插值口径与边界情况。
 */
class PercentileTest {

    /** 浮点比较容差。 */
    private static final double DELTA = 1.0E-9D;

    @Test
    void computesPercentilesOnKnownSamples() {
        long[] samples = new long[100];
        for (int index = 0; index < samples.length; index++) {
            samples[index] = index + 1L;
        }

        double[] percentiles = LatencyStats.p50p95p99(samples);

        assertEquals(50.5D, percentiles[0], DELTA);
        assertEquals(95.05D, percentiles[1], DELTA);
        assertEquals(99.01D, percentiles[2], DELTA);
    }

    @Test
    void computesPercentilesForSmallWindow() {
        long[] samples = {50L, 10L, 40L, 20L, 30L};

        double[] percentiles = LatencyStats.p50p95p99(samples);

        assertEquals(30D, percentiles[0], DELTA);
        assertEquals(48D, percentiles[1], DELTA);
        assertEquals(49.6D, percentiles[2], DELTA);
    }

    @Test
    void handlesEmptyAndSingleSample() {
        assertArrayEquals(new double[] {0D, 0D, 0D}, LatencyStats.p50p95p99(new long[0]), DELTA);
        assertArrayEquals(new double[] {0D, 0D, 0D}, LatencyStats.p50p95p99((long[]) null), DELTA);
        assertArrayEquals(new double[] {7D, 7D, 7D}, LatencyStats.p50p95p99(new long[] {7L}), DELTA);
    }

    @Test
    void doesNotMutateInputOrder() {
        long[] samples = {3L, 1L, 2L};
        long[] copy = Arrays.copyOf(samples, samples.length);

        LatencyStats.percentile(samples, LatencyStats.P50);

        assertArrayEquals(copy, samples);
    }

    @Test
    void clampsOutOfRangePercentiles() {
        long[] samples = {10L, 20L, 30L};

        assertEquals(10D, LatencyStats.percentile(samples, -1D), DELTA);
        assertEquals(30D, LatencyStats.percentile(samples, 2D), DELTA);
    }

    @Test
    void supportsCollectionInput() {
        List<Long> samples = new ArrayList<>(Arrays.asList(10L, 20L, 30L, 40L));

        double[] percentiles = LatencyStats.p50p95p99(samples);

        assertEquals(25D, percentiles[0], DELTA);
        assertEquals(38.5D, percentiles[1], DELTA);
        assertEquals(39.7D, percentiles[2], DELTA);
    }
}
