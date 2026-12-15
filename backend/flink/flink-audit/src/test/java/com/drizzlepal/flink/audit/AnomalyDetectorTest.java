package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.cep.AnomalyDetector;
import com.drizzlepal.flink.audit.model.AuditAlert;
import com.drizzlepal.flink.audit.model.AuditEvent;

import org.apache.flink.streaming.api.datastream.DataStream;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.apache.flink.util.CloseableIterator;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link AnomalyDetector} 集成测试：在 MiniCluster 上验证 CEP 错误突增规则在阈值上触发、阈值下不触发。
 */
class AnomalyDetectorTest {

    /** 错误突增阈值。 */
    private static final int THRESHOLD = 5;

    /** 单次采集的最大元素数。 */
    private static final int MAX_COLLECT = 100;

    @Test
    void errorSpikeTriggersWhenThresholdReached() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        for (int index = 0; index <= THRESHOLD; index++) {
            events.add(TestSupport.errorEvent("auth", 1000L + index * 1000L));
        }

        DataStream<AuditAlert> alerts = AnomalyDetector.detect(env.fromData(events),
                TestSupport.cepConfig(THRESHOLD, 1));

        List<AuditAlert> result = collect(alerts);

        assertEquals(1, result.size());
        AuditAlert alert = result.get(0);
        assertEquals(AnomalyDetector.ALERT_ERROR_SPIKE, alert.getAlertType());
        assertEquals("auth", alert.getResourceId());
        assertEquals("auth", alert.getModule());
        assertEquals("HIGH", alert.getSeverity());
        assertEquals("1min", alert.getWindow());
        assertTrue(alert.getCount() >= THRESHOLD, "命中数量应不小于阈值，实际 " + alert.getCount());
        assertTrue(alert.getTsMs() > 0L);
    }

    @Test
    void errorSpikeDoesNotTriggerBelowThreshold() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        for (int index = 0; index < THRESHOLD - 1; index++) {
            events.add(TestSupport.errorEvent("auth", 1000L + index * 1000L));
        }

        DataStream<AuditAlert> alerts = AnomalyDetector.detect(env.fromData(events),
                TestSupport.cepConfig(THRESHOLD, 1));

        assertTrue(collect(alerts).isEmpty());
    }

    @Test
    void errorSpikeIgnoresEventsOutsideWindow() throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.getExecutionEnvironment();
        env.setParallelism(1);
        List<AuditEvent> events = new ArrayList<>();
        for (int index = 0; index <= THRESHOLD; index++) {
            events.add(TestSupport.errorEvent("auth", 1000L + index * 120000L));
        }

        DataStream<AuditAlert> alerts = AnomalyDetector.detect(env.fromData(events),
                TestSupport.cepConfig(THRESHOLD, 1));

        assertTrue(collect(alerts).isEmpty());
    }

    /**
     * 采集有界作业的全部输出。
     *
     * @param stream 待采集数据流
     * @return 输出列表
     * @throws Exception 作业执行失败时抛出
     */
    private static List<AuditAlert> collect(DataStream<AuditAlert> stream) throws Exception {
        List<AuditAlert> result = new ArrayList<>();
        try (CloseableIterator<AuditAlert> iterator = stream.executeAndCollect()) {
            while (iterator.hasNext() && result.size() < MAX_COLLECT) {
                result.add(iterator.next());
            }
        }
        return result;
    }
}
