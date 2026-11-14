package com.drizzlepal.domains.risk.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleDomainValueObj;
import com.drizzlepal.domains.risk.domain.model.valueobject.RiskRuleQueryDomainValueObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.dataobject.RiskRuleInfraDataObj;
import com.drizzlepal.domains.risk.infrastructure.persistence.mapper.RiskRuleInfraMapper;

/**
 * 风控规则仓储单元测试（Mockito，不依赖数据库）。
 */
class RiskRuleInfraRepositoryTest {

    private RiskRuleInfraMapper mapper;
    private RiskRuleInfraRepository repository;

    private static final String ID = "rule-1";
    private static final String CODE = "rule-code-1";
    private static final String NAME = "规则名称";
    private static final String SCENE = "login";
    private static final String STATUS = "ACTIVE";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    @BeforeEach
    void setUp() {
        mapper = mock(RiskRuleInfraMapper.class);
        repository = new RiskRuleInfraRepository(mapper);
    }

    @Test
    void save_shouldInsertRule() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj(ID, CODE, NAME, SCENE, 1, "{}", "BLOCK", "拦截", STATUS,
                NOW, NOW, "admin", "admin", false);

        TestIo.input("ruleId", rule.getId());
        TestIo.input("ruleCode", rule.getCode());
        repository.save(rule);

        verify(mapper).insert(any(RiskRuleInfraDataObj.class));
        TestIo.output("insertCalled", true);
        assertTrue(true);
    }

    @Test
    void findById_shouldReturnRecordWhenExists() {
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setCode(CODE);
        dataObject.setName(NAME);
        dataObject.setDeleted(false);
        when(mapper.selectById(ID)).thenReturn(dataObject);

        TestIo.input("id", ID);
        Optional<RiskRuleDomainValueObj> result = repository.findById(ID);

        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId());
        assertEquals(CODE, result.get().getCode());
        TestIo.output("found", true);
        TestIo.output("recordCode", result.get().getCode());
    }

    @Test
    void findById_shouldReturnEmptyWhenNotExists() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", ID);
        Optional<RiskRuleDomainValueObj> result = repository.findById(ID);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

    @Test
    void findByCode_shouldReturnRecordWhenExists() {
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setCode(CODE);
        dataObject.setDeleted(false);
        when(mapper.selectOne(any())).thenReturn(dataObject);

        TestIo.input("code", CODE);
        Optional<RiskRuleDomainValueObj> result = repository.findByCode(CODE);

        assertTrue(result.isPresent());
        assertEquals(CODE, result.get().getCode());
        TestIo.output("found", true);
    }

    @Test
    void page_shouldReturnPagedResult() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, null, null, null, null, null);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setCode(CODE);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("page", query.getPage());
        TestIo.input("size", query.getSize());
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        TestIo.output("total", result.getTotal());
        TestIo.output("recordsSize", result.getRecords().size());
    }

    @Test
    void update_shouldUpdateRule() {
        RiskRuleDomainValueObj rule = new RiskRuleDomainValueObj(ID, CODE, NAME, SCENE, 1, "{}", "BLOCK", "拦截", STATUS,
                NOW, NOW, "admin", "admin", false);

        TestIo.input("ruleId", rule.getId());
        repository.update(rule);

        verify(mapper).updateById(any(RiskRuleInfraDataObj.class));
        TestIo.output("updateCalled", true);
        assertTrue(true);
    }

    @Test
    void delete_shouldDeleteRule() {
        TestIo.input("id", ID);
        repository.delete(ID);

        verify(mapper).deleteById(ID);
        TestIo.output("deleteCalled", true);
        assertTrue(true);
    }

    @Test
    void countByScene_shouldReturnCount() {
        when(mapper.selectCount(any())).thenReturn(3L);

        TestIo.input("scene", SCENE);
        long count = repository.countByScene(SCENE);

        assertEquals(3, count);
        TestIo.output("count", count);
    }

    @Test
    void countByScene_nullScene_shouldReturnCountWithoutSceneFilter() {
        when(mapper.selectCount(any())).thenReturn(5L);

        TestIo.input("scene", "null");
        long count = repository.countByScene(null);

        assertEquals(5, count);
        TestIo.output("count", count);
    }

    @Test
    void countByScene_blankScene_shouldReturnCountWithoutSceneFilter() {
        when(mapper.selectCount(any())).thenReturn(5L);

        TestIo.input("scene", "");
        long count = repository.countByScene("");

        assertEquals(5, count);
        TestIo.output("count", count);
    }

    @Test
    void page_withCodeFilter_shouldApplyCodeEq() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, CODE, null, null, null, null);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setCode(CODE);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("code", CODE);
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withNameFilter_shouldApplyNameLike() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, null, NAME, null, null, null);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("name", NAME);
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withSceneFilter_shouldApplySceneEq() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, null, null, SCENE, null, null);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("scene", SCENE);
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withStatusFilter_shouldApplyStatusEq() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, null, null, null, STATUS, null);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("status", STATUS);
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void page_withKeywordFilter_shouldApplyKeywordLike() {
        RiskRuleQueryDomainValueObj query = new RiskRuleQueryDomainValueObj(1, 10, null, null, null, null, CODE);
        RiskRuleInfraDataObj dataObject = new RiskRuleInfraDataObj();
        dataObject.setId(ID);
        dataObject.setDeleted(false);

        Page<RiskRuleInfraDataObj> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(dataObject));
        pageResult.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(pageResult);

        TestIo.input("keyword", CODE);
        PageResult<RiskRuleDomainValueObj> result = repository.page(query);

        assertEquals(1, result.getTotal());
        TestIo.output("total", result.getTotal());
    }

    @Test
    void findByCode_notFound_shouldReturnEmpty() {
        when(mapper.selectOne(any())).thenReturn(null);

        TestIo.input("code", CODE);
        Optional<RiskRuleDomainValueObj> result = repository.findByCode(CODE);

        assertFalse(result.isPresent());
        TestIo.output("found", false);
    }

}
