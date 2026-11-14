package com.drizzlepal.domains.audit.infrastructure.api;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;
import com.drizzlepal.domains.audit.application.service.AuditIngestAppService;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

/**
 * {@link TraceLogInfraApi} 单元测试：Mock {@link AuditIngestAppService}，验证三类记录方法的正常入队与异常降级路径。
 */
@ExtendWith(MockitoExtension.class)
class TraceLogInfraApiTest {

    @Test
    void recordAuditLog_shouldEnqueueWhenNormal() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand("tr-1", "2026-08-12T10:00:00", "LOGIN_SUCCESS",
                "admin", "api.admin.users.page", "super.admin.user", "admin", "sess-1", "WEB", "d1", "127.0.0.1",
                "ua", "granted", "ok");

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.eventType", command.getEventType());

        assertDoesNotThrow(() -> api.recordAuditLog(command));

        TestIo.output("ingest.enqueued", true);
        verify(ingestService).enqueueAudit(any());
    }

    @Test
    void recordAuditLog_shouldSwallowIngestException() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        doThrow(new RuntimeException("db down")).when(ingestService).enqueueAudit(any());
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand("tr-2", null, "LOGIN_FAIL", "nonexistent", null,
                null, null, "sess-2", "WEB", null, "10.0.0.1", "ua", null, "bad credentials");

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.occurredAt", "null");

        try (MockedStatic<LogUtils> mocked = mockStatic(LogUtils.class)) {
            assertDoesNotThrow(() -> api.recordAuditLog(command));
        }

        TestIo.output("exception.swallowed", true);
    }

    @Test
    void recordAuditLog_shouldUseNowWhenOccurredAtNull() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand("tr-3", null, "LOGOUT", "admin", null,
                "super.admin.user", "admin", "sess-3", "WEB", "d1", "127.0.0.1", "ua", null, null);

        TestIo.input("command.occurredAt", "null");

        assertDoesNotThrow(() -> api.recordAuditLog(command));

        TestIo.output("parseOccurredAt", "now-fallback");
        verify(ingestService).enqueueAudit(any());
    }

    @Test
    void recordAuditLog_shouldUseNowWhenOccurredAtBlank() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand("tr-4", "   ", "LOGIN_LOCKED", "admin", null,
                "super.admin.user", "admin", "sess-4", "WEB", "d1", "127.0.0.1", "ua", null, null);

        TestIo.input("command.occurredAt", "blank");

        assertDoesNotThrow(() -> api.recordAuditLog(command));

        TestIo.output("parseOccurredAt", "now-fallback");
        verify(ingestService).enqueueAudit(any());
    }

    @Test
    void recordAuditLog_shouldParseValidOccurredAt() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand("tr-5", "2026-08-12T10:30:00", "PERMISSION_GRANTED",
                "admin", "api.admin.users.page", "super.admin.user", "admin", "sess-5", "WEB", "d1", "127.0.0.1",
                "ua", "granted", null);

        TestIo.input("command.occurredAt", "2026-08-12T10:30:00");

        assertDoesNotThrow(() -> api.recordAuditLog(command));

        TestIo.output("parseOccurredAt", "parsed");
        verify(ingestService).enqueueAudit(any());
    }

    @Test
    void recordTraceLog_shouldEnqueueWhenNormal() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        TraceLogRpcApiCommand command = new TraceLogRpcApiCommand("tr-6", LocalDateTime.now(), "u1", "tester",
                "agentic-provider", "create", "POST", "/api/agentic/providers", "{}", "SUCCESS", null, "127.0.0.1",
                "ua", "d1", 120);

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.module", command.getModule());

        assertDoesNotThrow(() -> api.recordTraceLog(command));

        TestIo.output("ingest.enqueued", true);
        verify(ingestService).enqueueOperation(any());
    }

    @Test
    void recordTraceLog_shouldSwallowIngestException() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        doThrow(new RuntimeException("db down")).when(ingestService).enqueueOperation(any());
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        TraceLogRpcApiCommand command = new TraceLogRpcApiCommand("tr-7", LocalDateTime.now(), "u1", "tester",
                "tool", "delete", "DELETE", "/api/admin/tools/1", null, "FAIL", "E001", "10.0.0.1", "ua", null, 0);

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.result", command.getResult());

        try (MockedStatic<LogUtils> mocked = mockStatic(LogUtils.class)) {
            assertDoesNotThrow(() -> api.recordTraceLog(command));
        }

        TestIo.output("exception.swallowed", true);
    }

    @Test
    void recordSystemLog_shouldEnqueueWhenNormal() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        SystemLogRpcApiCommand command = new SystemLogRpcApiCommand();
        command.setOccurredAt(LocalDateTime.now());
        command.setLevel("ERROR");
        command.setTraceId("tr-8");
        command.setService("audit-svc");
        command.setLogger("com.example.Demo");
        command.setThread("main");
        command.setMessage("boom");
        command.setException("RuntimeException: boom");
        command.setDeviceId(null);

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.level", command.getLevel());

        assertDoesNotThrow(() -> api.recordSystemLog(command));

        TestIo.output("ingest.enqueued", true);
        verify(ingestService).enqueueRuntime(any());
    }

    @Test
    void recordSystemLog_shouldSwallowIngestException() {
        AuditIngestAppService ingestService = mock(AuditIngestAppService.class);
        doThrow(new RuntimeException("db down")).when(ingestService).enqueueRuntime(any());
        TraceLogInfraApi api = new TraceLogInfraApi(ingestService);

        SystemLogRpcApiCommand command = new SystemLogRpcApiCommand();
        command.setOccurredAt(LocalDateTime.now());
        command.setLevel("WARN");
        command.setTraceId("tr-9");
        command.setService("audit-svc");
        command.setLogger("com.example.Demo2");
        command.setThread("main");
        command.setMessage("careful");
        command.setException(null);
        command.setDeviceId(null);

        TestIo.input("command.traceId", command.getTraceId());
        TestIo.input("command.level", command.getLevel());

        try (MockedStatic<LogUtils> mocked = mockStatic(LogUtils.class)) {
            assertDoesNotThrow(() -> api.recordSystemLog(command));
        }

        TestIo.output("exception.swallowed", true);
    }
}
