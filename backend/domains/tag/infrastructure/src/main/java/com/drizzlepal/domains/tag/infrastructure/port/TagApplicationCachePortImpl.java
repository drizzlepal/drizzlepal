package com.drizzlepal.domains.tag.infrastructure.port;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTreeNode;
import com.drizzlepal.domains.tag.application.dto.TagResult;
import com.drizzlepal.domains.tag.application.model.TagCacheNames;
import com.drizzlepal.domains.tag.application.port.TagApplicationCachePort;

@Component
public class TagApplicationCachePortImpl implements TagApplicationCachePort {

    private final Cache cache;
    private final Cache categoryTreeCache;
    private final Cache tagTreeCache;

    public TagApplicationCachePortImpl(CacheManager cacheManager) {
        this.cache = cacheManager.getCache(TagCacheNames.TAG_ITEM);
        this.categoryTreeCache = cacheManager.getCache(TagCacheNames.CATEGORY_TREE);
        this.tagTreeCache = cacheManager.getCache(TagCacheNames.TAG_TREE);
    }

    @Override
    public Optional<TagResult> get(String itemKey, Class<TagResult> class1) {
        return cache.get(itemKey, class1);
    }

    @Override
    public void put(String itemKey, TagResult loaded) {
        cache.put(itemKey, loaded);
    }

    @Override
    public Optional<Object> getCategoryTreeCache(String operatorId, Class<Object> class1) {
        return categoryTreeCache.get(operatorId, class1);
    }

    @Override
    public void putCategoryTreeCache(String operatorId, List<TagCategoryTreeNode> tree) {
        categoryTreeCache.put(operatorId, tree);
    }

    @Override
    public Optional<Object> getTagTreeCache(String operatorId, Class<Object> class1) {
        return tagTreeCache.get(operatorId, class1);
    }

    @Override
    public void putTagTreeCache(String operatorId, List<TagCategoryTagTreeNode> tree) {
        tagTreeCache.put(operatorId, tree);
    }

}
