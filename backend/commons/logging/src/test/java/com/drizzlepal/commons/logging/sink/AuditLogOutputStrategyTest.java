package com.drizzlepal.commons.logging.sink;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.Marker;

import ch.qos.logback.classic.spi.ILoggingEvent;

import com.alibaba.fastjson2.JSONObject;
import com.drizzlepal.commons.logging.LogContext;
import com.drizzlepal.commons.logging.LogMarkers;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.api.LogRpcApi;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * {@link AuditLogOutputStrategy} 单元测试：验证 TRACE/AUDIT Marker 路由、
 * 认证审计事件解析与 {@code firstNonBlank}/{@code isAuditEventType}/{@code describeDetail} 等私有方法。
 */
class AuditLogOutputStrategyTest {

    /** 捕获 recordTraceLog/recordAuditLog 调用参数的测试用 LogRpcApi。 */
    static class CapturingLogRpcApi implements LogRpcApi {
        TraceLogRpcApiCommand traceCommand;
        AuditLogRpcApiCommand auditCommand;

        @Override
        public void recordTraceLog(TraceLogRpcApiCommand command) {
            this.traceCommand = command;
        }

        @Override
        public void recordAuditLog(AuditLogRpcApiCommand command) {
            this.auditCommand = command;
        }

        @Override
        public void recordSystemLog(com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand command) {
            // 不关心运行日志
        }
    }

    private AuditLogOutputStrategy newStrategy(LogRpcApi logRpcApi) {
        return new AuditLogOutputStrategy("test-model", logRpcApi);
    }

    private ILoggingEvent mockTraceEvent() {
        ILoggingEvent event = mock(ILoggingEvent.class);
        Marker marker = mock(Marker.class);
        when(marker.getName()).thenReturn(LogMarkers.TRACE_NAME);
        List<Marker> markers = new ArrayList<>();
        markers.add(marker);
        when(event.getMarkerList()).thenReturn(markers);
        when(event.getTimeStamp()).thenReturn(System.currentTimeMillis());
        return event;
    }

    private ILoggingEvent mockAuditEvent() {
        ILoggingEvent event = mock(ILoggingEvent.class);
        Marker marker = mock(Marker.class);
        when(marker.getName()).thenReturn(LogMarkers.AUDIT_NAME);
        List<Marker> markers = new ArrayList<>();
        markers.add(marker);
        when(event.getMarkerList()).thenReturn(markers);
        when(event.getTimeStamp()).thenReturn(System.currentTimeMillis());
        return event;
    }

    @Test
    void name_shouldReturnFixedName() {
        TestIo.input("strategy", new AuditLogOutputStrategy("model", null));
        TestIo.output("name", new AuditLogOutputStrategy("model", null).name());
        assertEquals("AuditLogOutputStrategy", new AuditLogOutputStrategy("model", null).name());
    }

    @Test
    void start_shouldNotThrow() {
        LogRpcApi api = mock(LogRpcApi.class);
        AuditLogOutputStrategy strategy = newStrategy(api);
        assertDoesNotThrow(() -> strategy.start(null));
        TestIo.output("started", true);
    }

    @Test
    void output_withTraceMarker_shouldRecordTraceLog() {
        LogContext.clear();
        LogContext.setTraceId("trace-1");
        LogContext.setTraceHappenedAt(System.currentTimeMillis());
        LogContext.setUserId("user-1");
        LogContext.setUsername("user1");
        LogContext.setGatewayFlag(true);
        LogContext.setInterfaceDesc("接口描述");
        LogContext.setInterfaceCode("com.test.Service#doSomething");
        LogContext.setHttpPath("/api/test");
        LogContext.setRemoteClientIp("127.0.0.1");
        LogContext.setUserAgent("test-agent");
        LogContext.setDeviceId("device-1");

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockTraceEvent();

        strategy.output(event);

        TestIo.input("marker", LogMarkers.TRACE_NAME);
        TestIo.output("traceCommand", api.traceCommand != null);
        assertNotNull(api.traceCommand, "TRACE Marker 应触发 recordTraceLog");
        assertEquals("user-1", api.traceCommand.getUserId());
        assertEquals("user1", api.traceCommand.getUsername());
        assertEquals("/api/test", api.traceCommand.getPath());
        assertEquals("127.0.0.1", api.traceCommand.getClientIp());
        LogContext.clear();
    }

    @Test
    void output_withErrorCode_shouldRecordTraceResultFail() {
        LogContext.clear();
        LogContext.setTraceId("trace-2");
        LogContext.setTraceHappenedAt(System.currentTimeMillis());
        LogContext.setErrorCode("IllegalArgumentException");

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockTraceEvent();

        strategy.output(event);

        TestIo.input("errorCode", "IllegalArgumentException");
        TestIo.output("result", api.traceCommand != null ? api.traceCommand.getResult() : null);
        assertEquals("FAIL", api.traceCommand.getResult(), "有 errorCode 时 result 应为 FAIL");
        LogContext.clear();
    }

    @Test
    void output_withoutErrorCode_shouldRecordTraceResultSuccess() {
        LogContext.clear();
        LogContext.setTraceId("trace-3");
        LogContext.setTraceHappenedAt(System.currentTimeMillis());

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockTraceEvent();

        strategy.output(event);

        TestIo.input("errorCode", null);
        TestIo.output("result", api.traceCommand != null ? api.traceCommand.getResult() : null);
        assertEquals("SUCCESS", api.traceCommand.getResult(), "无 errorCode 时 result 应为 SUCCESS");
        LogContext.clear();
    }

    @Test
    void output_withUnknownMarker_shouldNotRecordAnything() {
        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);

        ILoggingEvent event = mock(ILoggingEvent.class);
        Marker unknownMarker = mock(Marker.class);
        when(unknownMarker.getName()).thenReturn("UNKNOWN");
        List<Marker> markers = new ArrayList<>();
        markers.add(unknownMarker);
        when(event.getMarkerList()).thenReturn(markers);

        strategy.output(event);

        TestIo.input("marker", "UNKNOWN");
        TestIo.output("traceCommand", api.traceCommand);
        TestIo.output("auditCommand", api.auditCommand);
        assertNull(api.traceCommand, "未知 Marker 不应触发 recordTraceLog");
        assertNull(api.auditCommand, "未知 Marker 不应触发 recordAuditLog");
    }

    @Test
    void output_withNullEventType_shouldNotSendAuditLog() {
        LogContext.clear();
        LogContext.setAuditEventType(null);

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockAuditEvent();

        strategy.output(event);

        TestIo.input("eventType", null);
        TestIo.output("auditCommand", api.auditCommand);
        assertNull(api.auditCommand, "eventType 为 null 时不应上送认证审计日志");
        LogContext.clear();
    }

    @Test
    void output_withUnknownEventType_shouldNotSendAuditLog() {
        LogContext.clear();
        LogContext.setAuditEventType("UNKNOWN_EVENT");

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockAuditEvent();

        strategy.output(event);

        TestIo.input("eventType", "UNKNOWN_EVENT");
        TestIo.output("auditCommand", api.auditCommand);
        assertNull(api.auditCommand, "未知事件类型不应上送认证审计日志");
        LogContext.clear();
    }

    @Test
    void output_withLoginSuccessEventType_shouldSendAuditLog() {
        LogContext.clear();
        LogContext.setAuditEventType(AuditLogOutputStrategy.EVENT_LOGIN_SUCCESS);
        LogContext.setAuditPayload("{\"identifier\":\"admin\",\"userId\":\"u1\",\"username\":\"admin\"}");

        CapturingLogRpcApi api = new CapturingLogRpcApi();
        AuditLogOutputStrategy strategy = newStrategy(api);
        ILoggingEvent event = mockAuditEvent();

        strategy.output(event);

        TestIo.input("eventType", AuditLogOutputStrategy.EVENT_LOGIN_SUCCESS);
        TestIo.output("auditCommand", api.auditCommand != null);
        assertNotNull(api.auditCommand, "LOGIN_SUCCESS 应上送认证审计日志");
        assertEquals(AuditLogOutputStrategy.EVENT_LOGIN_SUCCESS, api.auditCommand.getEventType());
        assertEquals("admin", api.auditCommand.getIdentifier());
        LogContext.clear();
    }

    @Test
    void isAuditEventType_shouldMatchAllKnownEventTypes() {
        AuditLogOutputStrategy strategy = new AuditLogOutputStrategy("model", null);
        TestIo.input("method", "isAuditEventType");
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_LOGIN_SUCCESS));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_LOGIN_FAIL));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_LOGIN_LOCKED));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_LOGOUT));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_LOGOUT_ALL));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_REFRESH_REJECT));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_PERMISSION_GRANTED));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_RESOURCE_ACCESS_GRANTED));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_DATA_SCOPE_RESOLVED));
        assertTrue(invokeIsAuditEventType(strategy, AuditLogOutputStrategy.EVENT_USER_SCOPE_CHECKED));
        assertFalse(invokeIsAuditEventType(strategy, "UNKNOWN_EVENT"));
        assertFalse(invokeIsAuditEventType(strategy, null));
        TestIo.output("allKnown", true);
    }

    @Test
    void firstNonBlank_shouldReturnFirstNonBlank() {
        AuditLogOutputStrategy strategy = new AuditLogOutputStrategy("model", null);
        TestIo.input("method", "firstNonBlank");
        assertNull(invokeFirstNonBlank(strategy, (String[]) null));
        assertNull(invokeFirstNonBlank(strategy, new String[0]));
        assertNull(invokeFirstNonBlank(strategy, (String) null, (String) null));
        assertEquals("a", invokeFirstNonBlank(strategy, null, "a", "b"));
        assertEquals("b", invokeFirstNonBlank(strategy, "", null, "b"));
        assertEquals("c", invokeFirstNonBlank(strategy, "  ", "\t", "c"));
        TestIo.output("firstNonBlank", true);
    }

    @Test
    void describeDetail_shouldAssembleResourceResultReason() {
        AuditLogOutputStrategy strategy = new AuditLogOutputStrategy("model", null);
        TestIo.input("method", "describeDetail");

        JSONObject p1 = new JSONObject();
        p1.put("resourceId", "api.test");
        assertEquals("资源 api.test", invokeDescribeDetail(strategy, p1).trim());

        JSONObject p2 = new JSONObject();
        p2.put("result", "granted");
        assertEquals("结果 granted", invokeDescribeDetail(strategy, p2).trim());

        JSONObject p3 = new JSONObject();
        p3.put("reason", "用户名或密码错误");
        assertEquals("用户名或密码错误", invokeDescribeDetail(strategy, p3).trim());

        JSONObject p4 = new JSONObject();
        assertNull(invokeDescribeDetail(strategy, p4));

        TestIo.output("describeDetail", true);
    }

    // 以下为反射调用私有方法的辅助，避免改变类可见性。
    private boolean invokeIsAuditEventType(AuditLogOutputStrategy strategy, String eventType) {
        try {
            java.lang.reflect.Method m = AuditLogOutputStrategy.class.getDeclaredMethod("isAuditEventType", String.class);
            m.setAccessible(true);
            return (boolean) m.invoke(strategy, eventType);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String invokeFirstNonBlank(AuditLogOutputStrategy strategy, String... values) {
        try {
            java.lang.reflect.Method m = AuditLogOutputStrategy.class.getDeclaredMethod("firstNonBlank", String[].class);
            m.setAccessible(true);
            return (String) m.invoke(strategy, (Object) values);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String invokeDescribeDetail(AuditLogOutputStrategy strategy, JSONObject payload) {
        try {
            java.lang.reflect.Method m = AuditLogOutputStrategy.class.getDeclaredMethod("describeDetail", JSONObject.class);
            m.setAccessible(true);
            return (String) m.invoke(strategy, payload);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
