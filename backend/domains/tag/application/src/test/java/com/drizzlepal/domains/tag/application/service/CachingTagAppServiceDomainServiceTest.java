package com.drizzlepal.domains.tag.application.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;

import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.test.TestIo;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CachingTagAppServiceDomainServiceTest {

    @Test
    void shouldFillCacheOnFindByIdMissAndHitOnSecondCall() {
        TagAppService delegate = mock(TagAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagAppService service = new CachingTagAppService(delegate, cache);
        TagAppDto loaded = new TagAppDto("tag-1", "标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                List.of(), 0, "admin", "admin", null, null, false);
        when(cache.get("admin:tag-1", TagAppDto.class)).thenReturn(Optional.empty(), Optional.of(loaded));
        when(delegate.findById("tag-1", "admin")).thenReturn(loaded);
        TestIo.input("id", "tag-1");
        TestIo.output("name", service.findById("tag-1", "admin").getName());
        assertEquals("标签一", service.findById("tag-1", "admin").getName());
        assertEquals("标签一", service.findById("tag-1", "admin").getName());
        verify(delegate, times(1)).findById("tag-1", "admin");
        verify(cache).put("admin:tag-1", loaded);
    }

    @Test
    void shouldFillCacheOnFindByIdsPartialMiss() {
        TagAppService delegate = mock(TagAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagAppService service = new CachingTagAppService(delegate, cache);
        TagAppDto cached = new TagAppDto("tag-1", "缓存标签", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                List.of(), 0, "admin", "admin", null, null, false);
        TagAppDto loaded = new TagAppDto("tag-2", "数据库标签", "tag-2", List.of("cat-1"), "#00FF00", "描述",
                List.of(), 0, "admin", "admin", null, null, false);
        when(cache.get("admin:tag-1", TagAppDto.class)).thenReturn(Optional.of(cached));
        when(cache.get("admin:tag-2", TagAppDto.class)).thenReturn(Optional.empty());
        when(delegate.findByIds(List.of("tag-2"), "admin")).thenReturn(List.of(loaded));
        TestIo.input("ids", "[tag-1,tag-2]");
        TestIo.output("size", service.findByIds(List.of("tag-1", "tag-2"), "admin").size());
        assertEquals(2, service.findByIds(List.of("tag-1", "tag-2"), "admin").size());
        assertEquals("缓存标签", service.findByIds(List.of("tag-1", "tag-2"), "admin").get(0).getName());
        assertEquals("数据库标签", service.findByIds(List.of("tag-1", "tag-2"), "admin").get(1).getName());
        verify(cache, times(4)).put("admin:tag-2", loaded);
    }

    @Test
    void shouldDelegateCreateUpdateDeleteMergeAndPage() {
        TagAppService delegate = mock(TagAppService.class);
        TagCacheAppPort cache = mock(TagCacheAppPort.class);
        CachingTagAppService service = new CachingTagAppService(delegate, cache);
        CreateTagAppDto createCmd = new CreateTagAppDto("标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述", null);
        TagAppDto result = new TagAppDto("tag-1", "标签一", "tag-1", List.of("cat-1"), "#FF0000", "描述",
                List.of(), 0, "admin", "admin", null, null, false);
        when(delegate.create(createCmd, "admin")).thenReturn(result);
        TestIo.input("name", "标签一");
        TestIo.output("createdName", service.create(createCmd, "admin").getName());
        assertEquals("标签一", service.create(createCmd, "admin").getName());
        UpdateTagAppDto updateCmd = new UpdateTagAppDto("tag-1", "标签二", "tag-2", List.of("cat-1"), "#00FF00", "新描述",
                null);
        when(delegate.update(updateCmd, "admin")).thenReturn(result);
        service.update(updateCmd, "admin");
        verify(delegate).update(updateCmd, "admin");
        service.delete("tag-1", "admin");
        verify(delegate).delete("tag-1", "admin");
        MergeTagAppDto mergeCmd = new MergeTagAppDto("tag-1", "tag-2");
        when(delegate.merge(mergeCmd, "admin")).thenReturn(result);
        service.merge(mergeCmd, "admin");
        verify(delegate).merge(mergeCmd, "admin");
        PageResult<TagAppDto> page = new PageResult<>(List.of(result), 1, 1, 10);
        when(delegate.page(isA(Pageable.class), isNull(), isNull(), eq("admin"))).thenReturn(page);
        PageResult<TagAppDto> returned = service.page(new com.drizzlepal.domains.common.domain.repository.Pageable(1, 10),
                null, null, "admin");
        TestIo.output("pageTotal", returned.getTotal());
        assertEquals(1, returned.getTotal());
        assertSame(page, returned);
    }

}
