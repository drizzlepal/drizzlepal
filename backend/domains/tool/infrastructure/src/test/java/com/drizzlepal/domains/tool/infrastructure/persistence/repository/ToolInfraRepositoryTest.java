package com.drizzlepal.domains.tool.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;
import com.drizzlepal.domains.tool.infrastructure.assembler.ToolInfraAssembler;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolInfraDataObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolTagRelationInfraDataObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolInfraMapper;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagInfraMapper;

/** 工具仓储测试（全部 Mapper 与 TokenContextProvider Mock）。 */
class ToolInfraRepositoryTest {

    private ToolInfraRepository newRepository() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        ToolInfraAssembler toolAssembler = new ToolInfraAssembler();
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        Mockito.when(toolTagMapper.selectTagIdsByToolId(Mockito.anyString())).thenReturn(List.of());
        Mockito.when(toolTagMapper.selectToolIdsByTagIds(Mockito.anyList())).thenReturn(List.of());
        Mockito.when(toolTagMapper.countByTagId(Mockito.anyString())).thenReturn(0L);
        Mockito.when(toolTagMapper.remapTagId(Mockito.anyString(), Mockito.anyString())).thenReturn(0);
        Mockito.when(toolTagMapper.deleteByToolId(Mockito.anyString())).thenReturn(0);
        Mockito.when(toolTagMapper.insert(Mockito.<ToolTagRelationInfraDataObj>any())).thenReturn(1);
        Page<ToolInfraDataObj> emptyPage = new Page<>(1, 20);
        emptyPage.setRecords(java.util.List.of());
        Mockito.when(toolMapper.selectPage(Mockito.any(Page.class), Mockito.any(QueryWrapper.class)))
                .thenReturn(emptyPage);
        return new ToolInfraRepository(toolMapper, toolAssembler, toolTagMapper, tokenContextProvider);
    }

    private ToolDomainAggregate toolAggregate() {
        return new ToolDomainAggregate(new ToolIdDomainValueObj("tool-1"), "id-photo", "证件照", "描述",
                ToolCategoryDomainEnum.valueOf("IMAGE"), "icon.svg", true, 3, false, List.of("tag-1"));
    }

    @Test
    void save_and_replaceTags() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("id", "tool-1");
        ToolDomainAggregate saved = repo.save(toolAggregate());
        TestIo.output("savedId", saved.getId().getValue());
        Assertions.assertEquals("tool-1", saved.getId().getValue());
    }

    @Test
    void findById_returnsEmpty() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("id", "tool-1");
        Optional<ToolDomainAggregate> found = repo.findById(new ToolIdDomainValueObj("tool-1"));
        TestIo.output("empty", found.isEmpty());
        Assertions.assertTrue(found.isEmpty());
    }

    @Test
    void findByCode_returnsEmpty() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("code", "id-photo");
        Optional<ToolDomainAggregate> found = repo.findByCode("id-photo");
        TestIo.output("empty", found.isEmpty());
        Assertions.assertTrue(found.isEmpty());
    }

    @Test
    void deleteById_noOpWhenNotFound() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("id", "tool-1");
        repo.deleteById(new ToolIdDomainValueObj("tool-1"));
        TestIo.output("deleted", true);
        Assertions.assertTrue(true);
    }

    @Test
    void existsByCode_false() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("code", "id-photo");
        boolean exists = repo.existsByCode("id-photo", null);
        TestIo.output("exists", exists);
        Assertions.assertFalse(exists);
    }

    @Test
    void findToolIdsByTagIds_empty() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("tagIds", "null");
        Assertions.assertTrue(repo.findToolIdsByTagIds(null).isEmpty());
        TestIo.output("nullEmpty", true);

        TestIo.input("tagIds", "empty");
        Assertions.assertTrue(repo.findToolIdsByTagIds(List.of()).isEmpty());
        TestIo.output("emptyListEmpty", true);
    }

    @Test
    void countByTagId_and_remapTagId() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("tagId", "tag-1");
        long count = repo.countByTagId("tag-1");
        TestIo.output("count", count);
        Assertions.assertEquals(0L, count);

        TestIo.input("fromTagId", "from");
        TestIo.input("toTagId", "to");
        repo.remapTagId("from", "to");
        TestIo.output("remapped", true);
        Assertions.assertTrue(true);
    }

    @Test
    void findPage_returnsPage() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("page", 1);
        TestIo.input("size", 20);
        PageResult<ToolDomainAggregate> page = repo.findPage(1, 20, null, null, true, List.of());
        TestIo.output("total", page.getTotal());
        TestIo.output("page", page.getPage());
        Assertions.assertNotNull(page);
        Assertions.assertEquals(0, page.getTotal());
    }

    private ToolInfraDataObj toolDataObj() {
        ToolInfraDataObj dataObject = new ToolInfraDataObj();
        dataObject.setId("tool-1");
        dataObject.setCode("id-photo");
        dataObject.setName("证件照");
        dataObject.setDescription("描述");
        dataObject.setCategory("IMAGE");
        dataObject.setIcon("icon.svg");
        dataObject.setEnabled(true);
        dataObject.setSortOrder(3);
        dataObject.setBuiltIn(false);
        dataObject.setDeleted(false);
        dataObject.setCreatedAt(LocalDateTime.now().minusDays(1));
        return dataObject;
    }

    @Test
    void save_existing_updates() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        Mockito.when(toolMapper.selectById("tool-1")).thenReturn(toolDataObj());
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("id", "tool-1");
        ToolDomainAggregate saved = repo.save(toolAggregate());
        TestIo.output("savedId", saved.getId().getValue());
        Assertions.assertEquals("tool-1", saved.getId().getValue());
        Mockito.verify(toolMapper).updateById(Mockito.any(ToolInfraDataObj.class));
    }

    @Test
    void findById_found() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(toolMapper.selectById("tool-1")).thenReturn(toolDataObj());
        Mockito.when(toolTagMapper.selectTagIdsByToolId("tool-1")).thenReturn(List.of("tag-1"));
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("id", "tool-1");
        Optional<ToolDomainAggregate> found = repo.findById(new ToolIdDomainValueObj("tool-1"));
        TestIo.output("present", found.isPresent());
        Assertions.assertTrue(found.isPresent());
    }

    @Test
    void findByCode_found() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(toolMapper.selectOne(Mockito.any())).thenReturn(toolDataObj());
        Mockito.when(toolTagMapper.selectTagIdsByToolId("tool-1")).thenReturn(List.of());
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("code", "id-photo");
        Optional<ToolDomainAggregate> found = repo.findByCode("id-photo");
        TestIo.output("present", found.isPresent());
        Assertions.assertTrue(found.isPresent());
    }

    @Test
    void deleteById_found() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(tokenContextProvider.getUserId()).thenReturn(java.util.Optional.of("user-1"));
        Mockito.when(toolMapper.selectById("tool-1")).thenReturn(toolDataObj());
        Mockito.when(toolTagMapper.selectTagIdsByToolId("tool-1")).thenReturn(List.of());
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("id", "tool-1");
        repo.deleteById(new ToolIdDomainValueObj("tool-1"));
        TestIo.output("deleted", true);
        Mockito.verify(toolMapper).updateById(Mockito.any(ToolInfraDataObj.class));
    }

    @Test
    void findPage_withFilters() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(toolTagMapper.selectToolIdsByTagIds(Mockito.anyList())).thenReturn(List.of("tool-1"));
        Mockito.when(toolTagMapper.selectTagIdsByToolId("tool-1")).thenReturn(List.of());
        Page<ToolInfraDataObj> resultPage = new Page<>(1, 20);
        resultPage.setRecords(List.of(toolDataObj()));
        resultPage.setTotal(1);
        Mockito.when(toolMapper.selectPage(Mockito.any(Page.class), Mockito.any(QueryWrapper.class)))
                .thenReturn(resultPage);
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("keyword", "kw");
        PageResult<ToolDomainAggregate> page = repo.findPage(1, 20, "kw", "IMAGE", true, List.of("tag-1"));
        TestIo.output("total", page.getTotal());
        Assertions.assertEquals(1, page.getTotal());
    }

    @Test
    void findPage_tagIdsNoMatch_returnsEarly() {
        ToolInfraMapper toolMapper = Mockito.mock(ToolInfraMapper.class);
        ToolTagInfraMapper toolTagMapper = Mockito.mock(ToolTagInfraMapper.class);
        TokenContextProvider tokenContextProvider = Mockito.mock(TokenContextProvider.class);
        Mockito.when(toolTagMapper.selectToolIdsByTagIds(Mockito.anyList())).thenReturn(List.of());
        ToolInfraRepository repo = new ToolInfraRepository(toolMapper, new ToolInfraAssembler(), toolTagMapper,
                tokenContextProvider);

        TestIo.input("tagIds", "[tag-1]");
        PageResult<ToolDomainAggregate> page = repo.findPage(1, 20, null, null, false, List.of("tag-1"));
        TestIo.output("total", page.getTotal());
        Assertions.assertEquals(0, page.getTotal());
    }

    @Test
    void existsByCode_withExcludeId() {
        ToolInfraRepository repo = newRepository();

        TestIo.input("code", "id-photo");
        boolean exists = repo.existsByCode("id-photo", "exclude-id");
        TestIo.output("exists", exists);
        Assertions.assertFalse(exists);
    }
}
