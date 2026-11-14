package com.drizzlepal.domains.audit.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.domain.repository.AuthAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.OperationAuditRecordRepositoryDomainRepository;
import com.drizzlepal.domains.audit.domain.repository.RuntimeLogRecordRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.service.DomainService;

/**
 * AuditRetentionAppService 测试：过期日志物理清理，三类仓储各自清理并累计删除行数。
 */
@ExtendWith(MockitoExtension.class)
class AuditRetentionAppServiceTestDomainService implements DomainService {

    @Test
    void testCleanupAllThreeTypes() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditRetentionAppService service = new AuditRetentionAppService(opRepo, auRepo, rtRepo, 90, 90, 30);

        when(opRepo.deleteOccurredBefore(any())).thenReturn(100L);
        when(auRepo.deleteOccurredBefore(any())).thenReturn(200L);
        when(rtRepo.deleteOccurredBefore(any())).thenReturn(50L);

        TestIo.input("operationDays", 90);
        TestIo.input("auditDays", 90);
        TestIo.input("runtimeDays", 30);
        long deleted = service.cleanup();
        TestIo.output("deletedTotal", deleted);
        assertEquals(350L, deleted);

        verify(opRepo).deleteOccurredBefore(any(LocalDateTime.class));
        verify(auRepo).deleteOccurredBefore(any(LocalDateTime.class));
        verify(rtRepo).deleteOccurredBefore(any(LocalDateTime.class));
    }

    @Test
    void testCleanupZeroDeleted() {
        OperationAuditRecordRepositoryDomainRepository opRepo =
                mock(OperationAuditRecordRepositoryDomainRepository.class);
        AuthAuditRecordRepositoryDomainRepository auRepo =
                mock(AuthAuditRecordRepositoryDomainRepository.class);
        RuntimeLogRecordRepositoryDomainRepository rtRepo =
                mock(RuntimeLogRecordRepositoryDomainRepository.class);

        AuditRetentionAppService service = new AuditRetentionAppService(opRepo, auRepo, rtRepo, 1, 1, 1);

        when(opRepo.deleteOccurredBefore(any())).thenReturn(0L);
        when(auRepo.deleteOccurredBefore(any())).thenReturn(0L);
        when(rtRepo.deleteOccurredBefore(any())).thenReturn(0L);

        TestIo.input("scenario", "no-expired-logs");
        long deleted = service.cleanup();
        TestIo.output("deletedTotal", deleted);
        assertEquals(0L, deleted);
    }
}
