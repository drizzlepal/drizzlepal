package com.drizzlepal.domains.audit.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.application.dto.AuditAppDto;
import com.drizzlepal.domains.audit.application.dto.AuditIngestAppDto;
import com.drizzlepal.domains.audit.application.dto.OperationAuditAppDto;
import com.drizzlepal.domains.audit.application.dto.RuntimeLogAppDto;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.RuntimeLogRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.service.DomainService;

/**
 * AuditIngestAppService 测试：三类记录入队、批量冲刷落库、丢弃/待落库观测。
 */
@ExtendWith(MockitoExtension.class)
class AuditIngestAppServiceTestDomainService implements DomainService {

    @Test
    void testFlushPendingEmptyBuffer() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        TestIo.input("scenario", "empty-buffer");
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(0, flushed);
        verify(opRepo, times(0)).saveAll(anyList());
        verify(auRepo, times(0)).saveAll(anyList());
        verify(rtRepo, times(0)).saveAll(anyList());
    }

    @Test
    void testFlushPendingOperationsOnly() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        OperationAuditAppDto event = new OperationAuditAppDto();
        event.setTraceId("trace-1");
        event.setOccurredAt(LocalDateTime.now());
        event.setUserId("user-1");
        event.setUsername("user1");
        event.setModule("admin");
        event.setAction("create");
        event.setMethod("POST");
        event.setPath("/api/admin/users");
        event.setParamsDigest("digest");
        event.setResult("SUCCESS");
        event.setClientIp("127.0.0.1");
        event.setCostMs(15);
        buffer.enqueueOperation(event);

        TestIo.input("enqueuedOperations", 1);
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(1, flushed);
        verify(opRepo, times(1)).saveAll(anyList());
        verify(auRepo, times(0)).saveAll(anyList());
        verify(rtRepo, times(0)).saveAll(anyList());
    }

    @Test
    void testFlushPendingAuditsOnly() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        AuditAppDto event = new AuditAppDto("trace-2", LocalDateTime.now(), "LOGIN_SUCCESS", "identifier-1",
                "user-2", "user2", "session-1", "WEB", "device-1", "127.0.0.1", "UA", null, "resource-1",
                "granted", "detail");
        buffer.enqueueAudit(event);

        TestIo.input("enqueuedAudits", 1);
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(1, flushed);
        verify(auRepo, times(1)).saveAll(anyList());
    }

    @Test
    void testFlushPendingRuntimesOnly() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        RuntimeLogAppDto event = new RuntimeLogAppDto();
        event.setOccurredAt(LocalDateTime.now());
        event.setLevel("ERROR");
        event.setTraceId("trace-3");
        event.setService("auth");
        event.setLogger("com.drizzlepal.auth");
        event.setThread("main");
        event.setMessage("error occurred");
        event.setException("NullPointerException");
        event.setDeviceId("device-1");
        buffer.enqueueRuntime(event);

        TestIo.input("enqueuedRuntimes", 1);
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(1, flushed);
        verify(rtRepo, times(1)).saveAll(anyList());
    }

    @Test
    void testFlushPendingAllThreeTypes() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        OperationAuditAppDto opEvent = new OperationAuditAppDto();
        opEvent.setTraceId("trace-1");
        opEvent.setOccurredAt(LocalDateTime.now());
        opEvent.setUserId("user-1");
        opEvent.setModule("admin");
        opEvent.setAction("create");
        opEvent.setMethod("POST");
        opEvent.setPath("/api/admin/users");
        opEvent.setParamsDigest("digest");
        opEvent.setResult("SUCCESS");
        opEvent.setClientIp("127.0.0.1");
        opEvent.setCostMs(15);
        buffer.enqueueOperation(opEvent);

        AuditAppDto auEvent = new AuditAppDto("trace-2", LocalDateTime.now(), "LOGIN_SUCCESS", "identifier-1",
                "user-2", "user2", "session-1", "WEB", "device-1", "127.0.0.1", "UA", null, "resource-1",
                "granted", "detail");
        buffer.enqueueAudit(auEvent);

        RuntimeLogAppDto rtEvent = new RuntimeLogAppDto();
        rtEvent.setOccurredAt(LocalDateTime.now());
        rtEvent.setLevel("WARN");
        rtEvent.setTraceId("trace-3");
        rtEvent.setService("auth");
        rtEvent.setLogger("com.drizzlepal.auth");
        rtEvent.setThread("main");
        rtEvent.setMessage("warn occurred");
        rtEvent.setException(null);
        rtEvent.setDeviceId("device-1");
        buffer.enqueueRuntime(rtEvent);

        TestIo.input("enqueuedTotal", 3);
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(3, flushed);
        verify(opRepo, times(1)).saveAll(anyList());
        verify(auRepo, times(1)).saveAll(anyList());
        verify(rtRepo, times(1)).saveAll(anyList());
    }

    @Test
    void testFlushPendingBatchSizeBoundary() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        // 超过 BATCH_SIZE(500) 以触发多次 saveAll
        for (int i = 0; i < 503; i++) {
            OperationAuditAppDto event = new OperationAuditAppDto();
            event.setTraceId("trace-batch");
            event.setOccurredAt(LocalDateTime.now());
            event.setUserId("user-" + i);
            event.setModule("admin");
            event.setAction("create");
            event.setMethod("POST");
            event.setPath("/api/admin/users");
            event.setParamsDigest("digest");
            event.setResult("SUCCESS");
            event.setClientIp("127.0.0.1");
            event.setCostMs(10);
            buffer.enqueueOperation(event);
        }

        TestIo.input("enqueuedOperations", 503);
        int flushed = service.flushPending();
        TestIo.output("flushed", flushed);
        assertEquals(503, flushed);
        // 503 条分成 2 批（500 + 3）
        verify(opRepo, times(2)).saveAll(anyList());
    }

    @Test
    void testDroppedSoFarAndPendingSnapshot() {
        AuditIngestAppDto buffer = new AuditIngestAppDto();
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditIngestAppService service = new AuditIngestAppService(buffer, opRepo, auRepo, rtRepo);

        // 初始状态
        TestIo.input("scenario", "initial-state");
        TestIo.output("dropped", service.droppedSoFar());
        assertEquals(0L, service.droppedSoFar());
        Map<String, Integer> snapshot = service.pendingSnapshot();
        TestIo.output("pending", snapshot);
        assertEquals(0, snapshot.get("operations"));
        assertEquals(0, snapshot.get("audits"));
        assertEquals(0, snapshot.get("runtimes"));

        // 通过服务入队（覆盖 enqueue* 委托方法）
        OperationAuditAppDto opEvent = new OperationAuditAppDto();
        opEvent.setTraceId("trace-1");
        opEvent.setOccurredAt(LocalDateTime.now());
        opEvent.setUserId("user-1");
        opEvent.setModule("admin");
        opEvent.setAction("create");
        opEvent.setMethod("POST");
        opEvent.setPath("/api/admin/users");
        opEvent.setParamsDigest("digest");
        opEvent.setResult("SUCCESS");
        opEvent.setClientIp("127.0.0.1");
        opEvent.setCostMs(10);
        service.enqueueOperation(opEvent);

        AuditAppDto auEvent = new AuditAppDto("trace-2", LocalDateTime.now(), "LOGIN_SUCCESS", "identifier-1",
                "user-1", "user1", "session-1", "WEB", "device-1", "127.0.0.1", "UA",
                null, "resource-1", "granted", "detail");
        service.enqueueAudit(auEvent);

        RuntimeLogAppDto rtEvent = new RuntimeLogAppDto();
        rtEvent.setOccurredAt(LocalDateTime.now());
        rtEvent.setLevel("WARN");
        rtEvent.setTraceId("trace-3");
        rtEvent.setService("auth");
        rtEvent.setLogger("com.drizzlepal.auth");
        rtEvent.setThread("main");
        rtEvent.setMessage("warn occurred");
        rtEvent.setException(null);
        rtEvent.setDeviceId("device-1");
        service.enqueueRuntime(rtEvent);

        TestIo.input("scenario", "after-enqueue-via-service");
        TestIo.output("dropped", service.droppedSoFar());
        assertEquals(0L, service.droppedSoFar());
        snapshot = service.pendingSnapshot();
        TestIo.output("pending", snapshot);
        assertEquals(1, snapshot.get("operations"));
        assertEquals(1, snapshot.get("audits"));
        assertEquals(1, snapshot.get("runtimes"));
    }
}
