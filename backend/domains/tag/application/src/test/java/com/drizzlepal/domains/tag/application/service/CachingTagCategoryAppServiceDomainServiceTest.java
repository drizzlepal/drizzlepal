package com.drizzlepal.domains.tag.application.service;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CachingTagCategoryAppServiceDomainServiceTest {

    @Test
    void shouldCacheFindTreeAndFindTagTree() {
        TagCategoryAppService delegate = mock(TagCategoryAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagCategoryAppService service = new CachingTagCategoryAppService(delegate, cache);
        List<TagCategoryNodeAppDto> tree = List.of();
        when(cache.getCategoryTreeCache("admin", Object.class)).thenReturn(Optional.empty());
        when(delegate.findTree("admin")).thenReturn(tree);
        TestIo.input("operatorId", "admin");
        TestIo.output("treeSize", service.findTree("admin").size());
        assertEquals(0, service.findTree("admin").size());
        verify(cache, atLeastOnce()).putCategoryTreeCache("admin", tree);

        List<TagCategoryTagNodeAppDto> tagTree = List.of();
        when(cache.getTagTreeCache("admin", Object.class)).thenReturn(Optional.empty());
        when(delegate.findTagTree("admin")).thenReturn(tagTree);
        TestIo.output("tagTreeSize", service.findTagTree("admin").size());
        assertEquals(0, service.findTagTree("admin").size());
        verify(cache, atLeastOnce()).putTagTreeCache("admin", tagTree);
    }

    @Test
    void shouldReturnCachedTreesOnHit() {
        TagCategoryAppService delegate = mock(TagCategoryAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagCategoryAppService service = new CachingTagCategoryAppService(delegate, cache);
        List<TagCategoryNodeAppDto> cachedTree = List.of();
        when(cache.getCategoryTreeCache("admin", Object.class)).thenReturn(Optional.of(cachedTree));
        TestIo.input("operatorId", "admin");
        TestIo.output("treeSize", service.findTree("admin").size());
        assertEquals(0, service.findTree("admin").size());
        verify(delegate, never()).findTree("admin");

        List<TagCategoryTagNodeAppDto> cachedTagTree = List.of();
        when(cache.getTagTreeCache("admin", Object.class)).thenReturn(Optional.of(cachedTagTree));
        TestIo.output("tagTreeSize", service.findTagTree("admin").size());
        assertEquals(0, service.findTagTree("admin").size());
        verify(delegate, never()).findTagTree("admin");
    }

    @Test
    void shouldCacheFindTagTreeWithCategoryIds() {
        TagCategoryAppService delegate = mock(TagCategoryAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagCategoryAppService service = new CachingTagCategoryAppService(delegate, cache);
        List<TagCategoryTagNodeAppDto> tagTree = List.of();
        when(cache.getTagTreeCache("admin|cat-1", Object.class)).thenReturn(Optional.empty());
        when(delegate.findTagTree("admin", List.of("cat-1"))).thenReturn(tagTree);
        TestIo.output("tagTreeSize", service.findTagTree("admin", List.of("cat-1")).size());
        assertEquals(0, service.findTagTree("admin", List.of("cat-1")).size());
        verify(cache, atLeastOnce()).putTagTreeCache("admin|cat-1", tagTree);
    }

    @Test
    void shouldDelegateCreateUpdateFindByIdPageDelete() {
        TagCategoryAppService delegate = mock(TagCategoryAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagCategoryAppService service = new CachingTagCategoryAppService(delegate, cache);
        CreateTagCategoryAppDto createCmd = new CreateTagCategoryAppDto("心内科", null, 1, "心血管内科");
        TagCategoryAppDto result = new TagCategoryAppDto("cat-1", "心内科", null, 1, "心血管内科",
                "admin", "admin", null, null, false);
        when(delegate.create(createCmd, "admin")).thenReturn(result);
        TestIo.input("name", "心内科");
        TestIo.output("resultName", service.create(createCmd, "admin").getName());
        assertEquals("心内科", service.create(createCmd, "admin").getName());

        UpdateTagCategoryAppDto updateCmd = new UpdateTagCategoryAppDto("cat-1", "心内科二", null, 5, "新简介");
        when(delegate.update(updateCmd, "admin")).thenReturn(result);
        service.update(updateCmd, "admin");
        verify(delegate).update(updateCmd, "admin");

        when(delegate.findById("cat-1", "admin")).thenReturn(result);
        TagCategoryAppDto found = service.findById("cat-1", "admin");
        TestIo.output("foundName", found.getName());
        assertEquals("心内科", found.getName());

        PageResult<TagCategoryAppDto> page = new PageResult<>(List.of(result), 1, 1, 10);
        when(delegate.page(any(Pageable.class), any(), anyString())).thenReturn(page);
        PageResult<TagCategoryAppDto> paged = service.page(new Pageable(1, 10), null, "admin");
        TestIo.output("pageTotal", paged.getTotal());
        assertEquals(1, paged.getTotal());

        service.delete("cat-1", "admin");
        verify(delegate).delete("cat-1", "admin");
    }

}
