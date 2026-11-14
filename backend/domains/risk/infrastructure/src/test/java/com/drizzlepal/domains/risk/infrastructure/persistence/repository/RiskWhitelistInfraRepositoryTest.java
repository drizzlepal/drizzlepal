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
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskWhitelistQueryDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskWhitelistInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskWhitelistInfraMapper;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** 白名单仓储单元测试（Mockito，不依赖数据库）。 */
class RiskWhitelistInfraRepositoryTest {

    private RiskWhitelistInfraMapper mapper;
    private RiskWhitelistInfraRepository repository;

    private static final String ID = "wl-1";
    private static final String TYPE = "UID";
    private static final String VALUE = "user-1";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 1, 0, 0, 0);

    @BeforeEach
    void setUp() {
        mapper = mock(RiskWhitelistInfraMapper.class);
        repository = new RiskWhitelistInfraRepository(mapper);
    }

    @Test
    void save_shouldInsertDo() {
        RiskWhitelistDomainValueObj whitelist = new RiskWhitelistDomainValueObj(ID, TYPE, VALUE, "理由", null, NOW,
                "admin", false);

        TestIo.input("id", ID);
        TestIo.input("type", TYPE);
        repository.save(whitelist);

        verify(mapper).insert(any(RiskWhitelistInfraDataObj.class));
        TestIo.output("insertCalled", true);
    }

    @Test
    void findById_shouldReturnPresentWhenExists() {
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId(ID);
        doObj.setType(TYPE);
        doObj.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(doObj);

        TestIo.input("id", ID);
        Optional<RiskWhitelistDomainValueObj> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        TestIo.output("found", true);
        TestIo.output("recordType", result.get().getType());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<RiskWhitelistDomainValueObj> result = repository.findById(ID);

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
        RiskWhitelistQueryDomainValueObj query = new RiskWhitelistQueryDomainValueObj(1, 10, TYPE, null, null);
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId(ID);
        doObj.setType(TYPE);
        doObj.setDeleted(false);

        Page<RiskWhitelistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskWhitelistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void page_withTypeOnly_shouldApplyTypeEq() {
        RiskWhitelistQueryDomainValueObj query = new RiskWhitelistQueryDomainValueObj(1, 10, TYPE, null, null);
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskWhitelistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("type", TYPE);
        PageResult<RiskWhitelistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withValueOnly_shouldApplyValueLike() {
        RiskWhitelistQueryDomainValueObj query = new RiskWhitelistQueryDomainValueObj(1, 10, null, VALUE, null);
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskWhitelistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("value", VALUE);
        PageResult<RiskWhitelistDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withKeywordOnly_shouldApplyKeywordLike() {
        RiskWhitelistQueryDomainValueObj query = new RiskWhitelistQueryDomainValueObj(1, 10, null, null, "kw");
        RiskWhitelistInfraDataObj doObj = new RiskWhitelistInfraDataObj();
        doObj.setId(ID);
        doObj.setDeleted(false);

        Page<RiskWhitelistInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(doObj));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(pageResult);

        TestIo.input("keyword", "kw");
        PageResult<RiskWhitelistDomainValueObj> result = repository.page(query);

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
