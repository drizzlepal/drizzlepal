package com.drizzlepal.commons.logging;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;
import ch.qos.logback.classic.Level;

import com.drizzlepal.commons.logging.sink.RecordPolicy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link LogUtils} 单元测试：验证各级别日志方法、JSON 序列化与审计日志输出。
 */
class LogUtilsTest {

    @Test
    void toJson_shouldSerializeObject() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("key", "value");
        payload.put("number", 42);
        String json = LogUtils.toJson(payload);
        assertNotNull(json);
        assertTrue(json.contains("value"));
        assertTrue(json.contains("42"));
    }

    @Test
    void audit_eventType_payload_shouldSetMdcAndLog() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("identifier", "admin");
        LogUtils.audit("LOGIN_SUCCESS", payload);
        assertEquals("LOGIN_SUCCESS", LogContext.getAuditEventType().orElse(null));
        assertNotNull(LogContext.getAuditPayload().orElse(null));
        LogContext.clear();
    }

    @Test
    void audit_throwable_format_args_shouldLog() {
        RuntimeException ex = new RuntimeException("test error");
        LogUtils.audit(ex, "审计失败: {}", "reason");
        LogContext.clear();
    }

    @Test
    void debug_info_warn_error_shouldNotThrow() {
        LogUtils.debug("debug message");
        LogUtils.info("info message");
        LogUtils.warn("warn message");
        LogUtils.error("error message");
        LogUtils.error(new RuntimeException("ex"), "error with throwable: {}", "detail");
    }

    @Test
    void log_marker_level_format_args_shouldLog() {
        LogUtils.log(null, Level.INFO, "常规日志");
        LogUtils.log(null, Level.DEBUG, "调试日志: {}", "detail");
        LogUtils.log(null, Level.WARN, "警告日志");
        LogUtils.log(null, Level.ERROR, "错误日志: {}", "code");
    }

    @Test
    void log_withMarker_shouldLog() {
        LogUtils.log(null, Level.INFO, "带 marker 的日志");
    }
}
