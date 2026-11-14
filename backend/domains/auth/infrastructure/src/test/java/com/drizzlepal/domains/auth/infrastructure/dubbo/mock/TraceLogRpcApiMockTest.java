package com.drizzlepal.domains.auth.infrastructure.dubbo.mock;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.api.command.AuditLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.SystemLogRpcApiCommand;
import com.drizzlepal.domains.audit.api.command.TraceLogRpcApiCommand;

/**
 * {@link TraceLogRpcApiMock} 单元测试：审计服务不可用时的降级 Mock 丢弃审计事件。
 */
class TraceLogRpcApiMockTest {

    private final TraceLogRpcApiMock mock = new TraceLogRpcApiMock();

    @Test
    void recordAuditLog_discardsEvent() {
        AuditLogRpcApiCommand command = new AuditLogRpcApiCommand(
                "trace-1", "2026-08-12T10:00:00", "LOGIN_SUCCESS", "user-1",
                null, "user-1", "alice", null, "WEB", null,
                "127.0.0.1", "Mozilla/5.0", "granted", null);

        TestIo.input("eventType", "LOGIN_SUCCESS");
        assertDoesNotThrow(() -> mock.recordAuditLog(command));

        TestIo.output("discarded", true);
    }

    @Test
    void recordTraceLog_discardsEvent() {
        TraceLogRpcApiCommand command = new TraceLogRpcApiCommand(
                "trace-1", LocalDateTime.now(), "user-1", "alice",
                "auth", "create", "POST", "/api/auth/users", "{}",
                "success", null, "127.0.0.1", "Mozilla/5.0", null, 42);

        TestIo.input("action", "create");
        assertDoesNotThrow(() -> mock.recordTraceLog(command));

        TestIo.output("discarded", true);
    }

    @Test
    void recordSystemLog_discardsEvent() {
        SystemLogRpcApiCommand command = new SystemLogRpcApiCommand();
        command.setLevel("ERROR");
        command.setMessage("test error");
        command.setService("auth");

        TestIo.input("level", "ERROR");
        assertDoesNotThrow(() -> mock.recordSystemLog(command));

        TestIo.output("discarded", true);
    }
}
