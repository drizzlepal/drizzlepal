package com.drizzlepal.flink.audit;

import com.drizzlepal.flink.audit.config.AuditAnalyticsConfig;
import com.drizzlepal.flink.audit.model.AuditAlert;
import com.drizzlepal.flink.audit.model.AuditEvent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.util.UUID;

/**
 * 测试夹具：提供配置构造与审计事件构造的便捷方法，避免各个测试重复拼装 YAML 与 POJO。
 */
final class TestSupport {

    /** YAML 解析器。 */
    private static final ObjectMapper YAML_MAPPER = new ObjectMapper(new YAMLFactory());

    /**
     * 工具类禁止实例化。
     */
    private TestSupport() {
    }

    /**
     * 从内联 YAML 文本构造配置对象。
     *
     * @param yaml YAML 文本
     * @return 作业配置
     */
    static AuditAnalyticsConfig loadYaml(String yaml) {
        try {
            return YAML_MAPPER.readValue(yaml, AuditAnalyticsConfig.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("测试配置解析失败", e);
        }
    }

    /**
     * 加载模块自带的 {@code application.yml}。
     *
     * @return 作业配置
     */
    static AuditAnalyticsConfig bundledConfig() {
        return AuditAnalyticsConfig.load("application.yml");
    }

    /**
     * 构造只包含单个窗口的配置。
     *
     * @param name         窗口名称
     * @param sizeSeconds  窗口大小（秒）
     * @param slideSeconds 滑动步长（秒）
     * @return 作业配置
     */
    static AuditAnalyticsConfig windowConfig(String name, long sizeSeconds, long slideSeconds) {
        return loadYaml("flink:\n"
                + "  audit:\n"
                + "    windows:\n"
                + "      - name: \"" + name + "\"\n"
                + "        size-seconds: " + sizeSeconds + "\n"
                + "        slide-seconds: " + slideSeconds + "\n");
    }

    /**
     * 构造只调整 CEP 错误突增规则的配置。
     *
     * @param errorThreshold 错误突增阈值
     * @param windowMinutes  错误突增窗口（分钟）
     * @return 作业配置
     */
    static AuditAnalyticsConfig cepConfig(int errorThreshold, int windowMinutes) {
        return loadYaml("flink:\n"
                + "  audit:\n"
                + "    cep:\n"
                + "      error-spike:\n"
                + "        pattern: \"ERROR{" + errorThreshold + "+} within " + windowMinutes + " minute\"\n"
                + "        window-minutes: " + windowMinutes + "\n"
                + "        threshold: " + errorThreshold + "\n"
                + "        severity: HIGH\n"
                + "      login-fail-spike:\n"
                + "        threshold: 1000\n"
                + "        window-minutes: 5\n"
                + "        severity: HIGH\n"
                + "      anomalous-operation:\n"
                + "        threshold: 1000\n"
                + "        window-minutes: 1\n"
                + "        severity: MEDIUM\n"
                + "      sensitive-operation-anomaly:\n"
                + "        severity: HIGH\n");
    }

    /**
     * 构造告警去重相关配置。
     *
     * @param windowMinutes 去重窗口（分钟）
     * @return 作业配置
     */
    static AuditAnalyticsConfig dedupConfig(int windowMinutes) {
        return loadYaml("flink:\n"
                + "  audit:\n"
                + "    alerts:\n"
                + "      channels:\n"
                + "        - type: kafka\n"
                + "          topic: drizzlepal.alerts\n"
                + "      deduplication:\n"
                + "        window-minutes: " + windowMinutes + "\n"
                + "        key-by: alert_type,resource_id\n");
    }

    /**
     * 构造审计事件。
     *
     * @param category  事件类别
     * @param module    业务模块
     * @param action    动作
     * @param userId    用户 ID
     * @param level     日志级别
     * @param success   是否成功
     * @param latencyMs 耗时（毫秒）
     * @param tsMs      时间戳（毫秒）
     * @return 审计事件
     */
    static AuditEvent event(String category, String module, String action, String userId, String level,
                            boolean success, long latencyMs, long tsMs) {
        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setCategory(category);
        event.setModule(module);
        event.setAction(action);
        event.setUserId(userId);
        event.setLevel(level);
        event.setSuccess(success);
        event.setLatencyMs(latencyMs);
        event.setTsMs(tsMs);
        return event;
    }

    /**
     * 构造一条 ERROR 级别的运行日志事件。
     *
     * @param module 业务模块
     * @param tsMs   时间戳（毫秒）
     * @return 审计事件
     */
    static AuditEvent errorEvent(String module, long tsMs) {
        AuditEvent event = event(AuditEvent.CATEGORY_RUNTIME, module, "READ", null,
                AuditEvent.LEVEL_ERROR, false, 0L, tsMs);
        event.setMessage("java.lang.IllegalStateException: boom");
        return event;
    }

    /**
     * 构造告警对象。
     *
     * @param alertType  告警类型
     * @param resourceId 资源标识
     * @param tsMs       时间戳（毫秒）
     * @return 告警
     */
    static AuditAlert alert(String alertType, String resourceId, long tsMs) {
        AuditAlert alert = new AuditAlert();
        alert.setAlertId(UUID.randomUUID().toString());
        alert.setAlertType(alertType);
        alert.setResourceId(resourceId);
        alert.setSeverity("HIGH");
        alert.setModule("auth");
        alert.setCount(10);
        alert.setWindow("1min");
        alert.setTsMs(tsMs);
        return alert;
    }
}
