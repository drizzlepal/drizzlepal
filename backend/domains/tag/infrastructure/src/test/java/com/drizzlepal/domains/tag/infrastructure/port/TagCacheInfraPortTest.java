package com.drizzlepal.domains.tag.infrastructure.port;

import org.junit.jupiter.api.Test;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.commons.test.TestIo;
import com.drizzlepal.domains.tag.application.model.TagCacheNamesAppModel;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TagCacheInfraPortTest {

    @Test
    void evictAll_shouldClearAllThreeCaches() {
        CacheManager cacheManager = mock(CacheManager.class);
        Cache itemCache = mock(Cache.class);
        Cache categoryTreeCache = mock(Cache.class);
        Cache tagTreeCache = mock(Cache.class);
        when(cacheManager.getCache(TagCacheNamesAppModel.TAG_ITEM)).thenReturn(itemCache);
        when(cacheManager.getCache(TagCacheNamesAppModel.CATEGORY_TREE)).thenReturn(categoryTreeCache);
        when(cacheManager.getCache(TagCacheNamesAppModel.TAG_TREE)).thenReturn(tagTreeCache);
        TagCacheInfraPort port = new TagCacheInfraPort(cacheManager);

        TestIo.input("action", "evictAll");
        port.evictAll();

        verify(itemCache).clear();
        verify(categoryTreeCache).clear();
        verify(tagTreeCache).clear();
        TestIo.output("cleared", true);
    }

}
