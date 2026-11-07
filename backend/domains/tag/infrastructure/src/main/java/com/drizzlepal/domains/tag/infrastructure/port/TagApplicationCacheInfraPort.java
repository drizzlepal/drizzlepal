package com.drizzlepal.domains.tag.infrastructure.port;

import com.drizzlepal.domains.common.infrastructure.port.InfrastructurePort;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.model.TagCacheNamesAppModel;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;

@Component
public class TagApplicationCacheInfraPort implements TagCacheAppPort, InfrastructurePort {

    /**
     * 标签单项缓存。
     */
    private final Cache cache;
    /**
     * 标签类别树缓存。
     */
    private final Cache categoryTreeCache;
    /**
     * 标签树缓存。
     */
    private final Cache tagTreeCache;

    /**
     * 构造标签应用缓存基础设施端口。
     *
     * @param cacheManager 缓存管理器
     */
    public TagApplicationCacheInfraPort(CacheManager cacheManager) {
        this.cache = cacheManager.getCache(TagCacheNamesAppModel.TAG_ITEM);
        this.categoryTreeCache = cacheManager.getCache(TagCacheNamesAppModel.CATEGORY_TREE);
        this.tagTreeCache = cacheManager.getCache(TagCacheNamesAppModel.TAG_TREE);
    }

    @Override
    public Optional<TagAppDto> get(String itemKey, Class<TagAppDto> class1) {
        return cache.get(itemKey, class1);
    }

    @Override
    public void put(String itemKey, TagAppDto loaded) {
        cache.put(itemKey, loaded);
    }

    @Override
    public Optional<Object> getCategoryTreeCache(String operatorId, Class<Object> class1) {
        return categoryTreeCache.get(operatorId, class1);
    }

    @Override
    public void putCategoryTreeCache(String operatorId, List<TagCategoryNodeAppDto> tree) {
        categoryTreeCache.put(operatorId, tree);
    }

    @Override
    public Optional<Object> getTagTreeCache(String operatorId, Class<Object> class1) {
        return tagTreeCache.get(operatorId, class1);
    }

    @Override
    public void putTagTreeCache(String operatorId, List<TagCategoryTagNodeAppDto> tree) {
        tagTreeCache.put(operatorId, tree);
    }

}
