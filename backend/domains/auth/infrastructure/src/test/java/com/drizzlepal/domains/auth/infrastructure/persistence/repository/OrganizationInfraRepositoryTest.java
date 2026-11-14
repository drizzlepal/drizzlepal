package com.drizzlepal.domains.auth.infrastructure.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.auth.domain.model.aggregate.OrganizationDomainAggregate;
import com.drizzlepal.domains.auth.domain.model.enums.OrganizationStatusDomainEnum;
import com.drizzlepal.domains.auth.domain.model.valueobject.OrganizationIdDomainValueObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.OrganizationTagRelationInfraDataObj;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationInfraMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.mapper.OrganizationTagInfraMapper;

/**
 * {@link OrganizationInfraRepository} 单元测试（Mockito，不依赖数据库）。
 */
class OrganizationInfraRepositoryTest {

    private static final String ID = "org-1";
    private static final String NAME = "组织";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 8, 12, 10, 0, 0);

    private OrganizationInfraMapper mapper;
    private OrganizationTagInfraMapper tagMapper;
    private TokenContextProvider tokenContextProvider;
    private OrganizationInfraRepository repository;

    @BeforeEach
    void setUp() {
        mapper = mock(OrganizationInfraMapper.class);
        tagMapper = mock(OrganizationTagInfraMapper.class);
        tokenContextProvider = mock(TokenContextProvider.class);
        when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("admin"));
        repository = new OrganizationInfraRepository(mapper, tokenContextProvider, tagMapper);
    }

    @Test
    void save_new_insertsAndReplacesTags() {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(
                new OrganizationIdDomainValueObj(ID), NAME, null, 1,
                OrganizationStatusDomainEnum.ACTIVE, "desc");
        org.setTagIds(List.of("tag-1", "tag-2"));
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("orgId", ID);
        repository.save(org);

        TestIo.output("inserted", true);
        verify(mapper).insert(any(OrganizationInfraDataObj.class));
        verify(tagMapper).deleteByOrganizationId(ID);
        verify(tagMapper, times(2)).insert(any(OrganizationTagRelationInfraDataObj.class));
    }

    @Test
    void save_existing_updatesAndReplacesTags() {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(
                new OrganizationIdDomainValueObj(ID), NAME, null, 1,
                OrganizationStatusDomainEnum.ACTIVE, "desc");
        org.setTagIds(List.of("tag-1"));
        OrganizationInfraDataObj existed = new OrganizationInfraDataObj();
        existed.setId(ID);
        when(mapper.selectById(ID)).thenReturn(existed);

        TestIo.input("orgId", ID);
        repository.save(org);

        TestIo.output("updated", true);
        verify(mapper).updateById(any(OrganizationInfraDataObj.class));
        verify(tagMapper).deleteByOrganizationId(ID);
    }

    @Test
    void save_emptyTags_deletesOnly() {
        OrganizationDomainAggregate org = new OrganizationDomainAggregate(
                new OrganizationIdDomainValueObj(ID), NAME, null, 1,
                OrganizationStatusDomainEnum.ACTIVE, "desc");
        org.setTagIds(List.of());
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("orgId", ID);
        repository.save(org);

        TestIo.output("tagsCleared", true);
        verify(tagMapper).deleteByOrganizationId(ID);
        verify(tagMapper, never()).insert(any(OrganizationTagRelationInfraDataObj.class));
    }

    @Test
    void findById_found_mapsWithTags() {
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(tagMapper.selectTagIdsByOrganizationId(ID)).thenReturn(List.of("tag-1"));

        TestIo.input("id", ID);
        Optional<OrganizationDomainAggregate> result = repository.findById(new OrganizationIdDomainValueObj(ID));

        TestIo.output("present", result.isPresent());
        assertTrue(result.isPresent());
        assertEquals(ID, result.get().getId().getValue());
        assertEquals(List.of("tag-1"), result.get().getTagIds());
    }

    @Test
    void findById_notFound_returnsEmpty() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.findById(new OrganizationIdDomainValueObj("missing")).isPresent());

        TestIo.output("present", false);
    }

    @Test
    void findAll_returnsMappedList() {
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        when(mapper.selectList(any())).thenReturn(List.of(doObj));
        when(tagMapper.selectTagIdsByOrganizationId(ID)).thenReturn(List.of());

        TestIo.input("invoked", true);
        List<OrganizationDomainAggregate> result = repository.findAll();

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void findByParentId_returnsMappedList() {
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        when(mapper.selectList(any())).thenReturn(List.of(doObj));
        when(tagMapper.selectTagIdsByOrganizationId(ID)).thenReturn(List.of());

        TestIo.input("parentId", ID);
        List<OrganizationDomainAggregate> result = repository.findByParentId(new OrganizationIdDomainValueObj(ID));

        TestIo.output("size", result.size());
        assertEquals(1, result.size());
    }

    @Test
    void existsById_true() {
        when(mapper.selectById(ID)).thenReturn(new OrganizationInfraDataObj());

        TestIo.input("id", ID);
        assertTrue(repository.existsById(new OrganizationIdDomainValueObj(ID)));

        TestIo.output("exists", true);
    }

    @Test
    void existsById_false() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        assertFalse(repository.existsById(new OrganizationIdDomainValueObj("missing")));

        TestIo.output("exists", false);
    }

    @Test
    void existsByNameAndIdNot_withExcludeId() {
        when(mapper.selectCount(any())).thenReturn(1L);

        TestIo.input("name", NAME);
        TestIo.input("excludeId", ID);
        assertTrue(repository.existsByNameAndIdNot(NAME, new OrganizationIdDomainValueObj(ID)));

        TestIo.output("exists", true);
    }

    @Test
    void existsByNameAndIdNot_withoutExcludeId() {
        when(mapper.selectCount(any())).thenReturn(0L);

        TestIo.input("name", NAME);
        TestIo.input("excludeId", "null");
        assertFalse(repository.existsByNameAndIdNot(NAME, null));

        TestIo.output("exists", false);
    }

    @Test
    void deleteById_softDeletes() {
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        when(mapper.selectById(ID)).thenReturn(doObj);
        when(tagMapper.selectTagIdsByOrganizationId(ID)).thenReturn(List.of());

        TestIo.input("id", ID);
        repository.deleteById(new OrganizationIdDomainValueObj(ID));

        TestIo.output("softDeleted", true);
        verify(mapper).updateById(any(OrganizationInfraDataObj.class));
    }

    @Test
    void deleteById_notFound_noOp() {
        when(mapper.selectById(ID)).thenReturn(null);

        TestIo.input("id", "missing");
        repository.deleteById(new OrganizationIdDomainValueObj("missing"));

        TestIo.output("softDeleted", false);
        verify(mapper, never()).updateById(any(OrganizationInfraDataObj.class));
    }

    @Test
    void findPage_withKeyword_queries() {
        Page<OrganizationInfraDataObj> page = new Page<>(1, 10);
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        page.setRecords(List.of(doObj));
        page.setTotal(1L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(tagMapper.selectTagIdsByOrganizationId(ID)).thenReturn(List.of());

        TestIo.input("keyword", NAME);
        PageResult<OrganizationDomainAggregate> result = repository.findPage(1, 10, NAME);

        TestIo.output("total", result.getTotal());
        assertEquals(1, result.getTotal());
    }

    @Test
    void findPage_withoutKeyword_queries() {
        Page<OrganizationInfraDataObj> page = new Page<>(1, 10);
        OrganizationInfraDataObj doObj = new OrganizationInfraDataObj();
        doObj.setId(ID);
        doObj.setName(NAME);
        doObj.setStatus(OrganizationStatusDomainEnum.ACTIVE.name());
        page.setRecords(List.of());
        page.setTotal(0L);
        when(mapper.selectPage(any(Page.class), any())).thenReturn(page);
        when(tagMapper.selectTagIdsByOrganizationId(any())).thenReturn(List.of());

        TestIo.input("keyword", "null");
        PageResult<OrganizationDomainAggregate> result = repository.findPage(1, 10, null);

        TestIo.output("total", result.getTotal());
        assertEquals(0, result.getTotal());
    }
}
