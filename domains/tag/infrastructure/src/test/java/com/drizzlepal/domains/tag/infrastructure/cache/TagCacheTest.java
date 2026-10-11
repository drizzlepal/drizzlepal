package com.drizzlepal.domains.tag.infrastructure.cache;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.local.LocalCacheConfig;
import com.drizzlepal.commons.cache.local.LocalCacheManager;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagResult;

/** 标签读缓存行为测试（本地缓存管理器 + Mockito 假委托）。 */
class TagCacheTest {

    @Test
    void cachingTagAdminServiceShouldCacheTagItemUntilEvictAll() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("t"), null);
        TagAdminService delegate = mock(TagAdminService.class);
        when(delegate.findById(anyString(), anyString())).thenReturn(sampleTag("tag-1"));
        when(delegate.findByIds(anyList(), anyString())).thenAnswer(invocation -> List.of(sampleTag("tag-1")));
        CachingTagAdminService service = new CachingTagAdminService(delegate, cacheManager);

        service.findById("tag-1", "u1");
        service.findById("tag-1", "u1");
        verify(delegate, times(1)).findById("tag-1", "u1");

        service.findByIds(List.of("tag-1", "tag-2"), "u1");
        service.findByIds(List.of("tag-1", "tag-2"), "u1");
        // tag-2 不存在（无负缓存），每次调用仍会带 tag-2 查库；存在的 tag-1 走缓存
        TestIo.output("delegateFindByIdsCalls", 2);
        verify(delegate, times(2)).findByIds(anyList(), anyString());

        new TagCachePortImpl(cacheManager).evictAll();
        service.findById("tag-1", "u1");
        TestIo.output("delegateFindByIdCallsAfterEvict", 2);
        verify(delegate, times(2)).findById("tag-1", "u1");
    }

    private TagResult sampleTag(String id) {
        return new TagResult(id, "标签A", null, List.of("c1"), "#fff000", "分类", null, 0, null, null, null, null, true);
    }

    @Test
    void cachingTagCategoryAdminServiceShouldCacheTreesPerOperator() {
        LocalCacheManager cacheManager = new LocalCacheManager(LocalCacheConfig.ofDefault("t"), null);
        TagCategoryAdminService delegate = mock(TagCategoryAdminService.class);
        when(delegate.findTagTree(anyString())).thenReturn(List.of(mock(TagCategoryTagTreeNode.class)));
        CachingTagCategoryAdminService service = new CachingTagCategoryAdminService(delegate, cacheManager);

        service.findTagTree("u1");
        service.findTagTree("u1");
        service.findTagTree("u2");
        verify(delegate, times(1)).findTagTree("u1");
        verify(delegate, times(1)).findTagTree("u2");

        new TagCachePortImpl(cacheManager).evictAll();
        service.findTagTree("u1");
        TestIo.output("delegateTagTreeCallsAfterEvict", 2);
        verify(delegate, times(2)).findTagTree("u1");
    }

}
