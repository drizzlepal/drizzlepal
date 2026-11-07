package com.drizzlepal.domains.tag.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.tag.application.model.TagCacheNamesAppModel;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;

/**
 * 标签缓存失效端口实现：清空标签单项、类别树与类别+标签树三类缓存。
 */
@Component
public class TagCacheInfraPort implements TagCachePortDomainPort, InfrastructurePort {

    /**
     * 标签单项缓存。
     */
    private final Cache tagItemCache;

    /**
     * 标签类别树缓存。
     */
    private final Cache categoryTreeCache;

    /**
     * 标签树缓存。
     */
    private final Cache tagTreeCache;

    /**
     * 构造标签缓存失效端口实现。
     *
     * @param cacheManager
     *        缓存管理器
     */
    public TagCacheInfraPort(CacheManager cacheManager) {
        this.tagItemCache = cacheManager.getCache(TagCacheNamesAppModel.TAG_ITEM);
        this.categoryTreeCache = cacheManager.getCache(TagCacheNamesAppModel.CATEGORY_TREE);
        this.tagTreeCache = cacheManager.getCache(TagCacheNamesAppModel.TAG_TREE);
    }

    @Override
    public void evictAll() {
        tagItemCache.clear();
        categoryTreeCache.clear();
        tagTreeCache.clear();
    }

}
