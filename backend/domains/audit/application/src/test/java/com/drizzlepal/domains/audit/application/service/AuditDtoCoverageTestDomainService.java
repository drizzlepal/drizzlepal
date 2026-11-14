package com.drizzlepal.domains.audit.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditStatsAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.RegionStatAppDto;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.common.domain.service.DomainService;

/**
 * Audit DTO 覆盖率补齐：所有 DTO 的构造器、getter/setter 及缓冲区观测方法。
 */
class AuditDtoCoverageTestDomainService implements DomainService {

    @Test
    void testOperationAuditAppDtoAllFields() {
        OperationAuditAppDto dto = new OperationAuditAppDto("trace-1", LocalDateTime.now(), "user-1", "user1",
                "admin", "create", "POST", "/api/admin/users", "digest", "SUCCESS", "ERR",
                "127.0.0.1", "UA", "device-1", 42);

        TestIo.input("traceId", dto.getTraceId());
        TestIo.output("userId", dto.getUserId());
        TestIo.output("costMs", dto.getCostMs());
        assertEquals("trace-1", dto.getTraceId());
        assertEquals("user-1", dto.getUserId());
        assertEquals("admin", dto.getModule());
        assertEquals(42, dto.getCostMs());

        // 无参构造 + setter 覆盖
        OperationAuditAppDto empty = new OperationAuditAppDto();
        empty.setTraceId("t");
        empty.setOccurredAt(LocalDateTime.now());
        empty.setUserId("u");
        empty.setUsername("un");
        empty.setModule("m");
        empty.setAction("a");
        empty.setMethod("GET");
        empty.setPath("/p");
        empty.setParamsDigest("d");
        empty.setResult("r");
        empty.setErrorCode("e");
        empty.setClientIp("ip");
        empty.setUserAgent("ua");
        empty.setDeviceId("d");
        empty.setCostMs(0);
        assertEquals("t", empty.getTraceId());
    }

    @Test
    void testAuditAppDtoAllFields() {
        LocalDateTime now = LocalDateTime.now();
        AuditAppDto dto = new AuditAppDto("trace-1", now, "LOGIN_SUCCESS", "identifier-1",
                "user-1", "user1", "session-1", "WEB", "device-1", "127.0.0.1", "UA",
                "fail-reason", "resource-1", "granted", "detail");

        TestIo.input("eventType", dto.getEventType());
        TestIo.output("userId", dto.getUserId());
        assertEquals("trace-1", dto.getTraceId());
        assertEquals("LOGIN_SUCCESS", dto.getEventType());
        assertEquals("identifier-1", dto.getIdentifier());
        assertEquals("user-1", dto.getUserId());
        assertEquals("user1", dto.getUsername());
        assertEquals("session-1", dto.getSessionId());
        assertEquals("WEB", dto.getTerminal());
        assertEquals("device-1", dto.getDeviceId());
        assertEquals("127.0.0.1", dto.getClientIp());
        assertEquals("UA", dto.getUserAgent());
        assertEquals("fail-reason", dto.getFailReason());
        assertEquals("resource-1", dto.getResourceId());
        assertEquals("granted", dto.getResult());
        assertEquals("detail", dto.getDetail());
    }

    @Test
    void testRuntimeLogAppDtoAllFields() {
        RuntimeLogAppDto dto = new RuntimeLogAppDto(LocalDateTime.now(), "ERROR", "trace-1",
                "auth", "com.drizzlepal.auth", "main", "error message",
                "NullPointerException", "device-1");

        TestIo.input("level", dto.getLevel());
        TestIo.output("service", dto.getService());
        assertEquals("ERROR", dto.getLevel());
        assertEquals("trace-1", dto.getTraceId());
        assertEquals("auth", dto.getService());
        assertEquals("com.drizzlepal.auth", dto.getLogger());
        assertEquals("main", dto.getThread());
        assertEquals("error message", dto.getMessage());
        assertEquals("NullPointerException", dto.getException());
        assertEquals("device-1", dto.getDeviceId());

        // 无参构造 + setter 覆盖
        RuntimeLogAppDto empty = new RuntimeLogAppDto();
        empty.setOccurredAt(LocalDateTime.now());
        empty.setLevel("WARN");
        empty.setTraceId("t");
        empty.setService("s");
        empty.setLogger("l");
        empty.setThread("th");
        empty.setMessage("m");
        empty.setException(null);
        empty.setDeviceId("dev");
        assertEquals("WARN", empty.getLevel());
    }

    @Test
    void testAuditStatsAppDtoAllFields() {
        AuditStatsAppDto dto = new AuditStatsAppDto(100L, 80L, 15L, 5L);
        TestIo.input("operationTotal", dto.getOperationTotal());
        TestIo.output("auditFail", dto.getAuditFailCount());
        assertEquals(100L, dto.getOperationTotal());
        assertEquals(80L, dto.getAuditSuccessCount());
        assertEquals(15L, dto.getAuditFailCount());
        assertEquals(5L, dto.getRuntimeErrorCount());

        // 无参构造
        AuditStatsAppDto empty = new AuditStatsAppDto();
        assertEquals(0L, empty.getOperationTotal());
        assertEquals(0L, empty.getAuditSuccessCount());
        assertEquals(0L, empty.getAuditFailCount());
        assertEquals(0L, empty.getRuntimeErrorCount());
    }

    @Test
    void testRegionStatAppDtoAllFields() {
        RegionStatAppDto dto = new RegionStatAppDto("广东省", "广州市", 10L, 3L, 5L, 2L);
        TestIo.input("province", dto.getProvince());
        TestIo.output("operationCount", dto.getOperationCount());
        assertEquals("广东省", dto.getProvince());
        assertEquals("广州市", dto.getCity());
        assertEquals(10L, dto.getOperationCount());
        assertEquals(3L, dto.getAuditCount());
        assertEquals(5L, dto.getUniqueIpCount());
        assertEquals(2L, dto.getErrorCount());

        // addAuditCount
        dto.addAuditCount(7L);
        assertEquals(10L, dto.getAuditCount());

        // 无参构造
        RegionStatAppDto empty = new RegionStatAppDto();
        assertEquals(null, empty.getProvince());
        assertEquals(null, empty.getCity());
        assertEquals(0L, empty.getOperationCount());
    }

    @Test
    void testAuditIngestAppDtoBuffer() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();

        OperationAuditAppDto opEvent = new OperationAuditAppDto("trace-1", LocalDateTime.now(), "user-1",
                "user1", "admin", "create", "POST", "/api/admin/users", "digest", "SUCCESS",
                null, "127.0.0.1", "UA", "device-1", 10);
        buffer.enqueueOperation(opEvent);

        AuditAppDto auEvent = new AuditAppDto("trace-2", LocalDateTime.now(), "LOGIN_SUCCESS", "id-1",
                "user-1", "user1", null, null, null, null, null, null, null, null, null);
        buffer.enqueueAudit(auEvent);

        RuntimeLogAppDto rtEvent = new RuntimeLogAppDto(LocalDateTime.now(), "WARN", "trace-3",
                "auth", "logger", "thread", "msg", null, "device-1");
        buffer.enqueueRuntime(rtEvent);

        TestIo.input("operations", 1);
        TestIo.output("dropped", buffer.droppedSoFar());
        assertEquals(0L, buffer.droppedSoFar());
        Map<String, Integer> snapshot = buffer.pendingSnapshot();
        TestIo.output("pendingOps", snapshot.get("operations"));
        assertEquals(1, snapshot.get("operations"));
        assertEquals(1, snapshot.get("audits"));
        assertEquals(1, snapshot.get("runtimes"));
    }
}
