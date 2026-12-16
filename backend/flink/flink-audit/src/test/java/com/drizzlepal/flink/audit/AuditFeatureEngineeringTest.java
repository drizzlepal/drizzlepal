package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.feature.AuditFeatureEngineering;
import com.drizzlepal.flink.audit.model.AuditEvent;
import com.drizzlepal.flink.audit.model.AuditMetrics;

import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.util.CloseableIterator;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link AuditFeatureEngineering} 集成测试：在 MiniCluster 上跑真实窗口算子链，
 * 断言窗口触发后的 QPS、错误率、唯一用户与分位数耗时。
 */
class AuditFeatureEngineeringTest {

    /** 单次采集的最大元素数。 */
    private static final int MAX_COLLECT = 100;

    @Test
    void aggregatesTumblingWindowMetrics() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "CREATE", "u1",
                AuditEvent.LEVEL_INFO, true, 10L, 1000L));
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "CREATE", "u2",
                AuditEvent.LEVEL_INFO, true, 20L, 2000L));
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "CREATE", "u1",
                AuditEvent.LEVEL_INFO, true, 30L, 3000L));
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "CREATE", "u1",
                AuditEvent.LEVEL_INFO, true, 40L, 4000L));
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "DELETE", "u2",
                AuditEvent.LEVEL_ERROR, false, 50L, 5000L));

        DataStream<AuditEvent> stream = env.fromData(events);
        List<AuditMetrics> metrics = collect(
                AuditFeatureEngineering.enrich(stream, TestSupport.windowConfig("10s", 10L, 10L)));

        assertEquals(1, metrics.size());
        AuditMetrics window = metrics.get(0);
        assertEquals("10s", window.getWindow());
        assertEquals("tag", window.getModule());
        assertEquals(5L, window.getCount());
        assertEquals(1L, window.getErrorCount());
        assertEquals(2L, window.getUniqueUsers());
        assertEquals(30D, window.getP50LatencyMs(), 1.0E-9D);
        assertEquals(48D, window.getP95LatencyMs(), 1.0E-9D);
        assertEquals(49.6D, window.getP99LatencyMs(), 1.0E-9D);
        assertEquals(0.5D, window.getMetric(AuditMetrics.METRIC_QPS), 1.0E-9D);
        assertEquals(0.2D, window.getMetric(AuditMetrics.METRIC_ERROR_RATE), 1.0E-9D);
        assertEquals(10000L, window.getTsMs());
    }

    @Test
    void producesOverlappingSlidingWindows() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        for (int index = 0; index < 9; index++) {
            events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "content", "READ", "u1",
                    AuditEvent.LEVEL_INFO, true, 10L, 1000L + index * 1000L));
        }

        DataStream<AuditEvent> stream = env.fromData(events);
        List<AuditMetrics> metrics = collect(
                AuditFeatureEngineering.enrich(stream, TestSupport.windowConfig("10s-slide5s", 10L, 5L)));

        List<Long> counts = new ArrayList<>();
        for (AuditMetrics window : metrics) {
            assertEquals("10s-slide5s", window.getWindow());
            counts.add(window.getCount());
        }
        counts.sort(Long::compareTo);
        assertEquals(List.of(4L, 5L, 9L), counts);
    }

    @Test
    void keepsModulesIsolated() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "tag", "READ", "u1",
                AuditEvent.LEVEL_INFO, true, 10L, 1000L));
        events.add(TestSupport.event(AuditEvent.CATEGORY_OPERATION, "content", "READ", "u2",
                AuditEvent.LEVEL_INFO, true, 20L, 2000L));

        DataStream<AuditEvent> stream = env.fromData(events);
        List<AuditMetrics> metrics = collect(
                AuditFeatureEngineering.enrich(stream, TestSupport.windowConfig("10s", 10L, 10L)));

        assertEquals(2, metrics.size());
        for (AuditMetrics window : metrics) {
            assertEquals(1L, window.getCount());
            assertTrue(List.of("tag", "content").contains(window.getModule()));
        }
    }

    /**
     * 采集有界作业的全部输出。
     *
     * @param stream 待采集数据流
     * @return 输出列表
     * @throws Exception 作业执行失败时抛出
     */
    private static List<AuditMetrics> collect(DataStream<AuditMetrics> stream) throws Exception {
        List<AuditMetrics> result = new ArrayList<>();
        try (CloseableIterator<AuditMetrics> iterator = stream.executeAndCollect()) {
            while (iterator.hasNext() && result.size() < MAX_COLLECT) {
                result.add(iterator.next());
            }
        }
        return result;
    }
}
