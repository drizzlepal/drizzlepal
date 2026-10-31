package com.drizzlepal.domains.audit.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditIdDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationAuditRecordDomainValueObj;
import com.drizzlepal.domains.audit.domain.model.valueobject.OperationLogQueryDomainValueObj;
import com.drizzlepal.domains.audit.infrastructure.assembler.AuditRecordInfraAssembler;
import com.drizzlepal.domains.audit.infrastructure.persistence.dataobject.OperationLogInfraDataObj;
import com.drizzlepal.domains.audit.infrastructure.persistence.mapper.OperationLogInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

/** 操作审计记录仓储单元测试（Mockito，不依赖数据库）。 */
class OperationAuditRecordInfraRepositoryTest {

    private OperationLogInfraMapper mapper;
    private OperationAuditRecordInfraRepository repository;

    private static final String ID = "audit-1";
    private static final String TRACE_ID = "trace-123";
    private static final String USER_ID = "user-1";
    private static final String MODULE = "admin";
    private static final String ACTION = "create";
    private static final String RESULT = "SUCCESS";
    private static final String PATH = "/api/admin/users";
    private static final String USERNAME = "admin";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    @BeforeEach
    void setUp() {
        mapper = mock(OperationLogInfraMapper.class);
        repository = new OperationAuditRecordInfraRepository(mapper);
    }

    @Test
    void findById_shouldReturnRecordWhenExists() {
        OperationLogInfraDataObj dataObject = new OperationLogInfraDataObj();
        dataObject.setId(ID);
        dataObject.setTraceId(TRACE_ID);
        dataObject.setOccurredAt(NOW);
        dataObject.setUserId(USER_ID);
        dataObject.setModule(MODULE);
        dataObject.setAction(ACTION);
        dataObject.setResult(RESULT);
        dataObject.setPath(PATH);
        dataObject.setUsername(USERNAME);
        dataObject.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(dataObject);

        TestIo.input("id", ID);
        Optional<OperationAuditRecordDomainValueObj> result = repository
                .findById(new OperationAuditIdDomainValueObj(ID));

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(TRACE_ID, result.get().getTraceId());
        TestIo.output("found", true);
        TestIo.output("traceId", result.get().getTraceId());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<OperationAuditRecordDomainValueObj> result = repository
                .findById(new OperationAuditIdDomainValueObj(ID));

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void page_shouldReturnPagedResult() {
        OperationLogInfraDataObj dataObject = new OperationLogInfraDataObj();
        dataObject.setId(ID);
        dataObject.setTraceId(TRACE_ID);
        dataObject.setOccurredAt(NOW);
        dataObject.setUserId(USER_ID);
        dataObject.setModule(MODULE);
        dataObject.setAction(ACTION);
        dataObject.setResult(RESULT);
        dataObject.setPath(PATH);
        dataObject.setUsername(USERNAME);
        dataObject.setDeleted(false);

        Page<OperationLogInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        OperationLogQueryDomainValueObj query = new OperationLogQueryDomainValueObj(1, 10, NOW, NOW, USER_ID, MODULE,
                ACTION, RESULT, TRACE_ID, "");

        TestIo.input("page", query.page());
        TestIo.input("size", query.size());
        PageResult<OperationAuditRecordDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void findByTraceId_shouldReturnRecords() {
        OperationLogInfraDataObj dataObject = new OperationLogInfraDataObj();
        dataObject.setId(ID);
        dataObject.setTraceId(TRACE_ID);
        dataObject.setOccurredAt(NOW);
        dataObject.setUserId(USER_ID);
        dataObject.setDeleted(false);
        when(mapper.selectList(any())).thenReturn(List.of(dataObject));

        TestIo.input("traceId", TRACE_ID);
        List<OperationAuditRecordDomainValueObj> result = repository.findByTraceId(TRACE_ID, NOW, NOW);

        assertEquals(1, result.size());
        TestIo.output("resultSize", result.size());
    }

    @Test
    void countByResultSince_shouldReturnCounts() {
        when(mapper.selectMaps(any()))
                .thenReturn(List.of(Map.of("result", "SUCCESS", "cnt", 5L), Map.of("result", "FAILURE", "cnt", 1L)));

        TestIo.input("since", NOW);
        Map<String, Long> result = repository.countByResultSince(NOW);

        assertEquals(5, result.get("SUCCESS"));
        assertEquals(1, result.get("FAILURE"));
        TestIo.output("counts", result);
    }

    @Test
    void deleteOccurredBefore_shouldReturnDeletedCount() {
        when(mapper.delete(any())).thenReturn(3);

        TestIo.input("threshold", NOW);
        long count = repository.deleteOccurredBefore(NOW);

        assertEquals(3, count);
        TestIo.output("deletedCount", count);
    }

}
