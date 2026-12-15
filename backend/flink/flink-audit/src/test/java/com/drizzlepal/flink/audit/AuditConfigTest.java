package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 配置加载测试：验证模块自带的 {@code application.yml} 可被正确解析，
 * 并且 {@code ${ENV:default}} 占位符能被替换为环境变量或默认值。
 */
class AuditConfigTest {

    @Test
    void loadsBundledApplicationYml() {
        AuditAnalyticsConfig config = TestSupport.bundledConfig();

        assertNotNull(config.getFlink());
        AuditAnalyticsConfig.AuditConfig audit = config.getFlink().getAudit();
        assertNotNull(audit);

        AuditAnalyticsConfig.KafkaConfig kafka = audit.getKafka();
        assertNotNull(kafka);
        assertFalse(kafka.getBootstrapServers().contains("${"), "占位符应已被解析");
        assertFalse(kafka.getConsumerGroup().contains("${"));
        assertEquals(4, kafka.getTopics().size());
        assertTrue(kafka.getTopics().contains("drizzlepal.audit.operation"));
        assertTrue(kafka.getTopics().contains("drizzlepal.risk.events"));

        assertEquals("rocksdb", audit.getState().getBackend());
        assertEquals(6, audit.getWindows().size());
        assertEquals("10s", audit.getWindows().get(0).getName());
        assertEquals(10L, audit.getWindows().get(0).getSizeSeconds());
        assertEquals("5min", audit.getWindows().get(2).getName());
        assertEquals(5, audit.getWindows().get(2).getSizeMinutes());
        assertEquals(1, audit.getWindows().get(2).getSlideMinutes());
        assertEquals(1, audit.getWindows().get(4).getSizeHours());
        assertEquals(15, audit.getWindows().get(4).getSlideMinutes());
    }

    @Test
    void loadsCepAndSinkConfiguration() {
        AuditAnalyticsConfig.AuditConfig audit = TestSupport.bundledConfig().getFlink().getAudit();

        assertEquals(10, audit.getCep().getErrorSpike().getThreshold());
        assertEquals(1, audit.getCep().getErrorSpike().getWindowMinutes());
        assertEquals("HIGH", audit.getCep().getErrorSpike().getSeverity());
        assertEquals(20, audit.getCep().getLoginFailSpike().getThreshold());
        assertEquals(50, audit.getCep().getAnomalousOperation().getThreshold());
        assertEquals("HIGH", audit.getCep().getSensitiveOperationAnomaly().getSeverity());

        assertEquals("drizzlepal.audit.metrics.realtime", audit.getSink().getKafka().getTopics().getMetrics());
        assertEquals("drizzlepal.audit.alerts", audit.getSink().getKafka().getTopics().getAlerts());
        assertFalse(audit.getSink().getMysql().getJdbcUrl().contains("${"));
        assertEquals(6, audit.getExecution().getCheckpointing().getIntervalMs() / 10000);
        assertEquals(15, audit.getAlerts().getDeduplication().getWindowMinutes());
    }

    @Test
    void resolvesEnvironmentPlaceholders() {
        assertEquals("fallback", AuditAnalyticsConfig.resolvePlaceholders("${DP_AUDIT_UNSET_KEY:fallback}"));
        assertEquals("", AuditAnalyticsConfig.resolvePlaceholders("${DP_AUDIT_UNSET_KEY}"));
        assertEquals("plain-text", AuditAnalyticsConfig.resolvePlaceholders("plain-text"));
        assertEquals("a: localhost:9092",
                AuditAnalyticsConfig.resolvePlaceholders("a: ${DP_AUDIT_UNSET_KAFKA:localhost:9092}"));
    }

    @Test
    void resolvesNestedPlaceholderInYaml() {
        AuditAnalyticsConfig config = TestSupport.loadYaml("flink:\n"
                + "  audit:\n"
                + "    kafka:\n"
                + "      bootstrap-servers: ${DP_AUDIT_UNSET_KAFKA:127.0.0.1:29092}\n"
                + "      topics:\n"
                + "        - drizzlepal.audit.operation\n");

        assertEquals("drizzlepal.audit.operation",
                config.getFlink().getAudit().getKafka().getTopics().get(0));
    }

    @Test
    void keepsDefaultWindowNames() {
        AuditAnalyticsConfig.AuditConfig audit = TestSupport.bundledConfig().getFlink().getAudit();

        List<String> names = audit.getWindows().stream()
                .map(AuditAnalyticsConfig.WindowConfig::getName)
                .toList();

        assertEquals(List.of("10s", "1min", "5min", "15min", "1hour", "1day"), names);
    }
}
