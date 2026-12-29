package com.drizzlepal.domains.tag.infrastructure.port;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.model.TagCacheNamesAppModel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TagApplicationCacheInfraPortTest {

    private Cache tagItemCache;
    private Cache categoryTreeCache;
    private Cache tagTreeCache;
    private TagApplicationCacheInfraPort port;

    @BeforeEach
    void setUp() {
        CacheManager cacheManager = mock(CacheManager.class);
        tagItemCache = mock(Cache.class);
        categoryTreeCache = mock(Cache.class);
        tagTreeCache = mock(Cache.class);
        when(cacheManager.getCache(TagCacheNamesAppModel.TAG_ITEM)).thenReturn(tagItemCache);
        when(cacheManager.getCache(TagCacheNamesAppModel.CATEGORY_TREE)).thenReturn(categoryTreeCache);
        when(cacheManager.getCache(TagCacheNamesAppModel.TAG_TREE)).thenReturn(tagTreeCache);
        port = new TagApplicationCacheInfraPort(cacheManager);
    }

    @Test
    void itemCache_shouldDelegateGetAndPut() {
        TagAppDto dto = mock(TagAppDto.class);
        when(tagItemCache.get("key-1", TagAppDto.class)).thenReturn(Optional.of(dto));

        TestIo.input("key", "key-1");
        Optional<TagAppDto> result = port.get("key-1", TagAppDto.class);
        port.put("key-1", dto);

        assertEquals(Optional.of(dto), result);
        verify(tagItemCache).put("key-1", dto);
        TestIo.output("found", result.isPresent());
    }

    @Test
    void categoryTreeCache_shouldDelegateGetAndPut() {
        List<TagCategoryNodeAppDto> tree = List.of();
        when(categoryTreeCache.get("op-1", Object.class)).thenReturn(Optional.of(tree));

        TestIo.input("operatorId", "op-1");
        Optional<Object> result = port.getCategoryTreeCache("op-1", Object.class);
        port.putCategoryTreeCache("op-1", tree);

        assertEquals(Optional.of(tree), result);
        verify(categoryTreeCache).put("op-1", tree);
        TestIo.output("found", result.isPresent());
    }

    @Test
    void tagTreeCache_shouldDelegateGetAndPut() {
        List<TagCategoryTagNodeAppDto> tree = List.of();
        when(tagTreeCache.get("op-2", Object.class)).thenReturn(Optional.of(tree));

        TestIo.input("operatorId", "op-2");
        Optional<Object> result = port.getTagTreeCache("op-2", Object.class);
        port.putTagTreeCache("op-2", tree);

        assertEquals(Optional.of(tree), result);
        verify(tagTreeCache).put("op-2", tree);
        TestIo.output("found", result.isPresent());
    }

}
