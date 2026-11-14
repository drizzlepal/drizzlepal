package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskEventQueryDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskEventInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskEventInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 风险事件仓储单元测试（Mockito，不依赖数据库）：覆盖所有 if 分支。 */
class RiskEventInfraRepositoryUnitTest {

    private RiskEventInfraMapper mapper;
    private RiskEventInfraRepository repository;

    private static final String ID = "e1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 10, 0, 0);

    @BeforeEach
    void setUp() {
        mapper = mock(RiskEventInfraMapper.class);
        repository = new RiskEventInfraRepository(mapper);
    }

    @Test
    void save_shouldInsertDo() {
        RiskEventDomainValueObj event = new RiskEventDomainValueObj(ID, "LOGIN", "trace-1", "u1", "id1",
                "127.0.0.1", "dev1", 85, "HIGH", "BLOCK", "[\"R1\"]", "消息", NOW, NOW, "admin");

        TestIo.input("id", ID);
        TestIo.input("scene", "LOGIN");
        repository.save(event);

        verify(mapper).insert(any(RiskEventInfraDataObj.class));
        TestIo.output("insertCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenExists() {
        RiskEventInfraDataObj doObj = new RiskEventInfraDataObj();
        doObj.setId(ID);
        doObj.setScene("LOGIN");
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        Optional<RiskEventDomainValueObj> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        TestIo.output("found", true);
        TestIo.output("scene", result.get().getScene());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<RiskEventDomainValueObj> result = repository.findById(ID);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void page_allFiltersNull_shouldQuery() {
        RiskEventQueryDomainValueObj query = new RiskEventQueryDomainValueObj(1, 20, null, null, null, null, null,
                null, null, null, null);

        Page<RiskEventInfraDataObj> pageResult = new Page<>(1, 20);
        pageResult.setTotal(0L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskEventDomainValueObj> result = repository.page(query);

        assertEquals(0, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_allFiltersSet_shouldQuery() {
        RiskEventQueryDomainValueObj query = new RiskEventQueryDomainValueObj(1, 20, NOW, NOW, "LOGIN", "HIGH",
                "BLOCK", "u1", "id1", "trace-1", "kw");

        Page<RiskEventInfraDataObj> pageResult = new Page<>(1, 20);
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskEventDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void findByTraceId_shouldReturnList() {
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        TestIo.input("traceId", "trace-1");
        List<RiskEventDomainValueObj> result = repository.findByTraceId("trace-1");

        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void countByLevelSince_sinceNull_shouldAggregate() {
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        TestIo.input("since", "null");
        Map<String, Long> result = repository.countByLevelSince(null);

        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void countByLevelSince_sinceSet_shouldAggregate() {
        RiskEventInfraDataObj doObj = new RiskEventInfraDataObj();
        doObj.setRiskLevel("HIGH");
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(doObj));

        TestIo.input("since", NOW);
        Map<String, Long> result = repository.countByLevelSince(NOW);

        TestIo.output("count", result.get("HIGH"));
        assertEquals(1, result.get("HIGH"));
    }

    @Test
    void countByDecisionSince_sinceNull_shouldAggregate() {
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        TestIo.input("since", "null");
        Map<String, Long> result = repository.countByDecisionSince(null);

        TestIo.output("size", result.size());
        assertTrue(result.isEmpty());
    }

    @Test
    void countByDecisionSince_sinceSet_shouldAggregate() {
        RiskEventInfraDataObj doObj = new RiskEventInfraDataObj();
        doObj.setDecision("BLOCK");
        when(mapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(doObj));

        TestIo.input("since", NOW);
        Map<String, Long> result = repository.countByDecisionSince(NOW);

        TestIo.output("count", result.get("BLOCK"));
        assertEquals(1, result.get("BLOCK"));
    }

    @Test
    void deleteOccurredBefore_shouldDelete() {
        when(mapper.delete(any(LambdaQueryWrapper.class))).thenReturn(1);

        TestIo.input("threshold", NOW);
        long deleted = repository.deleteOccurredBefore(NOW);

        TestIo.output("deleted", deleted);
        assertEquals(1, deleted);
    }

}
