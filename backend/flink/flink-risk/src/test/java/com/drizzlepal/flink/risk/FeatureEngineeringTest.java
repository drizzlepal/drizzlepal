package com.drizzlepal.flink.risk;

import com.drizzlepal.flink.risk.config.RiskEngineConfig;
import com.drizzlepal.flink.risk.feature.FeatureEngineering;
import com.drizzlepal.flink.risk.model.RiskEvent;
import com.drizzlepal.flink.risk.support.TestConfigs;
import com.drizzlepal.flink.risk.support.TestEvents;
import org.apache.flink.streaming.api.datastream.SingleOutputStreamOperator;
import org.apache.flink.streaming.api.environment.StreamExecutionEnvironment;
import org.junit.jupiter.api.Test;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@link FeatureEngineering} 测试：MiniCluster（本地执行环境）真实运行算子，
 * 断言多窗口计数、去重画像与用户隔离逻辑。
 */
class FeatureEngineeringTest {

    @Test
    void accumulatesWindowFeatures() throws Exception {
        List<RiskEvent> events = new ArrayList<>();
        events.add(TestEvents.login(RiskEvent.TYPE_LOGIN_SUCCESS, TestEvents.USER,
                "10.1.1.1", "device-a", TestEvents.BASE_TS + 1_000L));
        events.add(TestEvents.login(RiskEvent.TYPE_LOGIN_FAIL, TestEvents.USER,
                "10.1.1.2", "device-b", TestEvents.BASE_TS + 2_000L));
        events.add(TestEvents.login(RiskEvent.TYPE_LOGIN_SUCCESS, TestEvents.USER,
                "10.1.1.1", "device-a", TestEvents.BASE_TS + 3_000L));
        events.add(TestEvents.transaction(TestEvents.USER, 100d, TestEvents.BASE_TS + 4_000L));

        List<RiskEvent> collected = run(events);
        assertEquals(4, collected.size());

        Map<String, String> third = collected.get(2).getAttributes();
        assertEquals("3", third.get("login_count_1m"));
        assertEquals("3", third.get("login_count_5m"));
        assertEquals("1", third.get("login_fail_count_1m"));
        assertEquals("1", third.get("login_fail_count_15m"));
        assertEquals("2", third.get("login_success_count_1m"));
        assertEquals("2", third.get("unique_ips_1h"));
        assertEquals("2", third.get("unique_devices_1d"));
        assertEquals("0.6667", third.get("login_success_rate_1m"));
        assertEquals("10.1.1.1", third.get("last_login_ip"));
        assertEquals("device-a", third.get("last_login_device"));
        assertEquals(Long.toString(TestEvents.BASE_TS + 3_000L), third.get("last_login_time"));
        assertEquals("1000", third.get("event_interval_ms"));

        Map<String, String> fourth = collected.get(3).getAttributes();
        assertEquals("3", fourth.get("login_count_1m"));
        assertEquals("0.0000", fourth.get("login_success_rate_1m"), "交易事件不参与登录成功率统计");
        assertEquals("1000", fourth.get("event_interval_ms"));
    }

    @Test
    void keepsStateIsolatedPerUser() throws Exception {
        RiskEvent first = TestEvents.login(RiskEvent.TYPE_LOGIN_FAIL, "user-a",
                "10.1.1.1", "device-a", TestEvents.BASE_TS + 1_000L);
        RiskEvent second = TestEvents.login(RiskEvent.TYPE_LOGIN_SUCCESS, "user-b",
                "10.1.1.2", "device-b", TestEvents.BASE_TS + 2_000L);

        List<RiskEvent> collected = run(List.of(first, second));
        assertEquals(2, collected.size());
        assertEquals("1", collected.get(0).getAttributes().get("login_count_1m"));
        assertEquals("1", collected.get(1).getAttributes().get("login_count_1m"));
        assertEquals("0", collected.get(1).getAttributes().get("login_fail_count_15m"));
    }

    @Test
    void countsOnlyBucketsInsideWindow() {
        List<Map.Entry<Long, Integer>> buckets = new ArrayList<>();
        buckets.add(new AbstractMap.SimpleEntry<>(100L, 3));
        buckets.add(new AbstractMap.SimpleEntry<>(101L, 2));
        buckets.add(new AbstractMap.SimpleEntry<>(90L, 7));
        assertEquals(5, FeatureEngineering.sumWindow(buckets, 101L, 2));
        assertEquals(12, FeatureEngineering.sumWindow(buckets, 101L, 15));
        assertEquals(2, FeatureEngineering.sumWindow(buckets, 101L, 1));
    }

    @Test
    void countsOnlyRecentProfileEntries() {
        long now = TestEvents.BASE_TS;
        List<Map.Entry<String, Long>> lastSeen = new ArrayList<>();
        lastSeen.add(new AbstractMap.SimpleEntry<>("ip-1", now - 30_000L));
        lastSeen.add(new AbstractMap.SimpleEntry<>("ip-2", now - 90_000L));
        lastSeen.add(new AbstractMap.SimpleEntry<>("ip-3", now - 3_600_000L));
        assertEquals(2, FeatureEngineering.countRecent(lastSeen, now, 5));
        assertEquals(3, FeatureEngineering.countRecent(lastSeen, now, 60));
    }

    @Test
    void derivesAttributeSuffixFromWindowName() {
        assertEquals("1m", FeatureEngineering.windowSuffix("1min", 1));
        assertEquals("15m", FeatureEngineering.windowSuffix("15min", 15));
        assertEquals("1h", FeatureEngineering.windowSuffix("1hour", 60));
        assertEquals("1d", FeatureEngineering.windowSuffix("1day", 1440));
        assertEquals("1h", FeatureEngineering.windowSuffix(null, 60));
        assertEquals("2d", FeatureEngineering.windowSuffix(null, 2880));
    }

    /**
     * 在本地 MiniCluster 上运行特征工程算子并收集结果。
     *
     * @param events 输入事件
     * @return 算子输出事件
     * @throws Exception 作业执行异常
     */
    private static List<RiskEvent> run(List<RiskEvent> events) throws Exception {
        StreamExecutionEnvironment env = StreamExecutionEnvironment.createLocalEnvironment(1);
        RiskEngineConfig config = TestConfigs.loadDefault();
        SingleOutputStreamOperator<RiskEvent> output = FeatureEngineering.enrich(env.fromData(events), config);
        return output.executeAndCollect(100);
    }
}
