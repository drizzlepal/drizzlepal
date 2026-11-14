package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuditQueryDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.AuthAuditEventTypeDomainValueObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.AuditInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.AuditInfraMapper;
import com.drizzlepal.domains.audit.infrastructure.port.IpLocationInfraPort;
import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link AuditRecordInfraRepository} 单元测试：Mock Mapper 与 IP 归属地端口，覆盖 toEnrichedDo 客户端 IP 空值分支、
 * findByTraceId 时间边界为空/非空分支、page 查询包装器全部字段为空/非空的条件分支。
 */
class AuditRecordInfraRepositoryUnitTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0);

    private AuditRecordInfraRepository newRepository(AuditInfraMapper mapper, IpLocationInfraPort ipLocationPort) {
        return new AuditRecordInfraRepository(mapper, ipLocationPort);
    }

    @Test
    void saveAll_emptyList_shouldNotIterate() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        TestIo.input("records.size", 0);
        repo.saveAll(List.of());

        TestIo.output("mapper.insert.times", 0);
        verify(mapper, times(0)).insert(any(AuditInfraDataObj.class));
    }

    @Test
    void saveAll_nullClientIp_shouldSkipIpLocation() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        AuthAuditRecordDomainValueObj record = new AuthAuditRecordDomainValueObj(
                "id-1", "trace-1", NOW, AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin",
                "super.admin.user", "admin", "sess-1", "WEB", "d1", null, "ua", null, null, null, null);

        TestIo.input("record.clientIp", "null");
        repo.saveAll(List.of(record));

        TestIo.output("ipLocation.resolve.times", 0);
        verify(mapper, times(1)).insert(any(AuditInfraDataObj.class));
        verify(ipLocationPort, times(0)).resolve(any());
    }

    @Test
    void saveAll_nonNullClientIp_shouldResolveIpLocation() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(ipLocationPort.resolve("1.2.3.4")).thenReturn(
                new com.drizzlepal.domains.audit.infrastructure.port.IpLocationResultInfraPort("中国", "浙江省", "杭州市"));
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        AuthAuditRecordDomainValueObj record = new AuthAuditRecordDomainValueObj(
                "id-2", "trace-1", NOW, AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin",
                "super.admin.user", "admin", "sess-2", "WEB", "d1", "1.2.3.4", "ua", null, null, null, null);

        TestIo.input("record.clientIp", "1.2.3.4");
        repo.saveAll(List.of(record));

        TestIo.output("ipLocation.resolve.times", 1);
        verify(mapper, times(1)).insert(any(AuditInfraDataObj.class));
        verify(ipLocationPort, times(1)).resolve("1.2.3.4");
    }

    @Test
    void findByTraceId_fromToNull_shouldSkipTimeBounds() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(mapper.selectList(any())).thenReturn(List.of());
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        TestIo.input("from", "null");
        TestIo.input("to", "null");
        List<AuthAuditRecordDomainValueObj> result = repo.findByTraceId("trace-1", null, null);

        TestIo.output("result.size", result.size());
        assertTrue(result.isEmpty());
        verify(mapper, times(1)).selectList(any());
    }

    @Test
    void findByTraceId_fromToNonNull_shouldApplyTimeBounds() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(mapper.selectList(any())).thenReturn(List.of());
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        LocalDateTime from = LocalDateTime.of(2026, 8, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 8, 12, 23, 59);

        TestIo.input("from", from.toString());
        TestIo.input("to", to.toString());
        List<AuthAuditRecordDomainValueObj> result = repo.findByTraceId("trace-1", from, to);

        TestIo.output("result.size", result.size());
        assertTrue(result.isEmpty());
        verify(mapper, times(1)).selectList(any());
    }

    @Test
    void page_allNullQuery_shouldApplyNoFilters() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(mapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<AuditInfraDataObj> p = inv.getArgument(0);
            p.setRecords(List.of());
            return null;
        });
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        AuditQueryDomainValueObj query = new AuditQueryDomainValueObj(1, 20, null, null, null, null, null, null, null);

        TestIo.input("query.eventType", "null");
        TestIo.input("query.keyword", "null");
        var result = repo.page(query);

        TestIo.output("result.total", result.getTotal());
        assertEquals(0, result.getTotal());
        verify(mapper, times(1)).selectPage(any(), any());
    }

    @Test
    void page_allNonNullQuery_shouldApplyAllFilters() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(mapper.selectPage(any(), any())).thenAnswer(inv -> {
            Page<AuditInfraDataObj> p = inv.getArgument(0);
            p.setRecords(List.of());
            return null;
        });
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        LocalDateTime from = LocalDateTime.of(2026, 8, 1, 0, 0);
        LocalDateTime to = LocalDateTime.of(2026, 8, 12, 23, 59);
        AuditQueryDomainValueObj query = new AuditQueryDomainValueObj(
                1, 20, from, to, AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS, "admin", "WEB", "trace-1", "keyword");

        TestIo.input("query.eventType", AuthAuditEventTypeDomainValueObj.LOGIN_SUCCESS);
        TestIo.input("query.keyword", "keyword");
        var result = repo.page(query);

        TestIo.output("result.total", result.getTotal());
        assertEquals(0, result.getTotal());
        verify(mapper, times(1)).selectPage(any(), any());
    }

    @Test
    void findById_notFound_shouldReturnEmpty() {
        AuditInfraMapper mapper = mock(AuditInfraMapper.class);
        IpLocationInfraPort ipLocationPort = mock(IpLocationInfraPort.class);
        when(mapper.selectById(any())).thenReturn(null);
        AuditRecordInfraRepository repo = newRepository(mapper, ipLocationPort);

        TestIo.input("id", "missing");
        Optional<AuthAuditRecordDomainValueObj> result = repo.findById(new AuthAuditIdDomainValueObj("missing"));

        TestIo.output("result.present", result.isPresent());
        assertTrue(result.isEmpty());
    }
}
