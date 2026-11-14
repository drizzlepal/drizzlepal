package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskBlacklistQueryDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskBlacklistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskBlacklistInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 黑名单仓储单元测试（Mockito，不依赖数据库）。 */
class RiskBlacklistInfraRepositoryTest {

    private RiskBlacklistInfraMapper mapper;
    private RiskBlacklistInfraRepository repository;

    private static final String ID = "bl-1";
    private static final String TYPE = "IP";
    private static final String VALUE = "1.2.3.4";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 0, 0, 0);

    @BeforeEach
    void setUp() {
        mapper = mock(RiskBlacklistInfraMapper.class);
        repository = new RiskBlacklistInfraRepository(mapper);
    }

    @Test
    void save_shouldInsertDo() {
        RiskBlacklistDomainValueObj blacklist = new RiskBlacklistDomainValueObj(ID, TYPE, VALUE, "理由", null, NOW,
                "admin", false);

        TestIo.input("id", ID);
        TestIo.input("type", TYPE);
        repository.save(blacklist);

        verify(mapper).insert(any(RiskBlacklistInfraDataObj.class));
        TestIo.output("insertCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenExists() {
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setType(TYPE);
        doObj.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        Optional<RiskBlacklistDomainValueObj> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        TestIo.output("found", true);
        TestIo.output("recordType", result.get().getType());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<RiskBlacklistDomainValueObj> result = repository.findById(ID);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void exists_shouldReturnTrueWhenExists() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TestIo.input("type", TYPE);
        TestIo.input("value", VALUE);
        boolean result = repository.exists(TYPE, VALUE);

        assertTrue(result);
        TestIo.output("exists", true);
    }

    @Test
    void exists_shouldReturnFalseWhenNotExists() {
        when(mapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);

        TestIo.input("type", TYPE);
        TestIo.input("value", VALUE);
        boolean result = repository.exists(TYPE, VALUE);

        assertFalse(result);
        TestIo.output("exists", false);
    }

    @Test
    void page_shouldReturnPagedResult() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(1, 10, TYPE, null, null);
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setType(TYPE);
        doObj.setDeleted(false);

        Page<RiskBlacklistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskBlacklistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void page_withValueAndKeyword_shouldApplyFilters() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(1, 10, TYPE, VALUE, "kw");
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskBlacklistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskBlacklistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withTypeOnly_shouldApplyTypeEq() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(1, 10, TYPE, null, null);
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskBlacklistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("type", TYPE);
        PageResult<RiskBlacklistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withValueOnly_shouldApplyValueLike() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(1, 10, null, VALUE, null);
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskBlacklistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("value", VALUE);
        PageResult<RiskBlacklistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withKeywordOnly_shouldApplyKeywordLike() {
        RiskBlacklistQueryDomainValueObj query = new RiskBlacklistQueryDomainValueObj(1, 10, null, null, "kw");
        RiskBlacklistInfraDataObj doObj = new RiskBlacklistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskBlacklistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("keyword", "kw");
        PageResult<RiskBlacklistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void delete_shouldDeleteById() {
        TestIo.input("id", ID);
        repository.delete(ID);

        verify(mapper).deleteById(ID);
        TestIo.output("deleteCalled", true);
    }

}
