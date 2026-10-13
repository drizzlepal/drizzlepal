package com.drizzlepal.domains.tag.infrastructure.cache;

import java.util.List;

import com.drizzlepal.commons.cache.api.Cache;
import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.command.CreateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.command.UpdateTagCategoryCommand;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryResult;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTagTreeNode;
import com.drizzlepal.domains.tag.application.admin.result.TagCategoryTreeNode;

/**
 * 标签类别管理服务缓存装饰器：类别树与类别+标签树按操作者维度缓存
 * （两棵树每次全量重建，且为 schedule 跨域高频消费点），其余方法直通委托。
 * 结果随数据权限按用户固化，权限变更的收敛窗口为缓存 TTL。
 */
public class CachingTagCategoryAdminService implements TagCategoryAdminService {

    private final TagCategoryAdminService delegate;

    private final Cache categoryTreeCache;

    private final Cache tagTreeCache;

    /**
     * 构造标签类别管理服务缓存装饰器。
     *
     * @param delegate
     *        真实标签类别管理服务
     * @param cacheManager
     *        缓存管理器
     */
    public CachingTagCategoryAdminService(TagCategoryAdminService delegate, CacheManager cacheManager) {
        this.delegate = delegate;
        this.categoryTreeCache = cacheManager.getCache(TagCacheNames.CATEGORY_TREE);
        this.tagTreeCache = cacheManager.getCache(TagCacheNames.TAG_TREE);
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryTreeNode> findTree(String operatorId) {
        Object cached = categoryTreeCache.get(operatorId, Object.class).orElse(null);
        if (cached != null) {
            return (List<TagCategoryTreeNode>) cached;
        }
        List<TagCategoryTreeNode> tree = delegate.findTree(operatorId);
        categoryTreeCache.put(operatorId, tree);
        return tree;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryTagTreeNode> findTagTree(String operatorId) {
        Object cached = tagTreeCache.get(operatorId, Object.class).orElse(null);
        if (cached != null) {
            return (List<TagCategoryTagTreeNode>) cached;
        }
        List<TagCategoryTagTreeNode> tree = delegate.findTagTree(operatorId);
        tagTreeCache.put(operatorId, tree);
        return tree;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryTagTreeNode> findTagTree(String operatorId, List<String> categoryIds) {
        String cacheKey = tagTreeCacheKey(operatorId, categoryIds);
        Object cached = tagTreeCache.get(cacheKey, Object.class).orElse(null);
        if (cached != null) {
            return (List<TagCategoryTagTreeNode>) cached;
        }
        List<TagCategoryTagTreeNode> tree = delegate.findTagTree(operatorId, categoryIds);
        tagTreeCache.put(cacheKey, tree);
        return tree;
    }

    private String tagTreeCacheKey(String operatorId, List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return operatorId;
        }
        return operatorId + "|" + categoryIds.stream().sorted().collect(java.util.stream.Collectors.joining(","));
    }

    @Override
    public TagCategoryResult create(CreateTagCategoryCommand command, String operatorId) {
        return delegate.create(command, operatorId);
    }

    @Override
    public TagCategoryResult update(UpdateTagCategoryCommand command, String operatorId) {
        return delegate.update(command, operatorId);
    }

    @Override
    public TagCategoryResult findById(String id, String operatorId) {
        return delegate.findById(id, operatorId);
    }

    @Override
    public PageResult<TagCategoryResult> page(Pageable pageable, String keyword, String operatorId) {
        return delegate.page(pageable, keyword, operatorId);
    }

    @Override
    public void delete(String id, String operatorId) {
        delegate.delete(id, operatorId);
    }

}
