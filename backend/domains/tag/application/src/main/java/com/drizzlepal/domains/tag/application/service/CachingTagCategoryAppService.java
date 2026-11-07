package com.drizzlepal.domains.tag.application.service;

import java.util.List;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryTagNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.TagCategoryNodeAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCategoryAppDto;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/**
 * 标签类别管理服务缓存装饰器：类别树与类别+标签树按操作者维度缓存 （两棵树每次全量重建，且为 schedule 跨域高频消费点），其余方法直通委托。
 * 结果随数据权限按用户固化，权限变更的收敛窗口为缓存 TTL。
 */
public class CachingTagCategoryAppService implements TagCategoryAppService, ApplicationService {

    /** 真实标签类别管理服务。 */
    private final TagCategoryAppService delegate;

    /** 标签缓存端口。 */
    private final TagCacheAppPort tagApplicationCachePort;

    /**
     * 构造标签类别管理服务缓存装饰器。
     *
     * @param delegate     真实标签类别管理服务
     * @param cacheManager 缓存管理器
     */
    public CachingTagCategoryAppService(TagCategoryAppService delegate, TagCacheAppPort tagApplicationCachePort) {
        this.delegate = delegate;
        this.tagApplicationCachePort = tagApplicationCachePort;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryNodeAppDto> findTree(String operatorId) {
        Object cached = tagApplicationCachePort.getCategoryTreeCache(operatorId, Object.class).orElseGet(() -> null);
        if (cached != null) {
            return (List<TagCategoryNodeAppDto>) cached;
        }
        List<TagCategoryNodeAppDto> tree = delegate.findTree(operatorId);
        tagApplicationCachePort.putCategoryTreeCache(operatorId, tree);
        return tree;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryTagNodeAppDto> findTagTree(String operatorId) {
        Object cached = tagApplicationCachePort.getTagTreeCache(operatorId, Object.class).orElseGet(() -> null);
        if (cached != null) {
            return (List<TagCategoryTagNodeAppDto>) cached;
        }
        List<TagCategoryTagNodeAppDto> tree = delegate.findTagTree(operatorId);
        tagApplicationCachePort.putTagTreeCache(operatorId, tree);
        return tree;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<TagCategoryTagNodeAppDto> findTagTree(String operatorId, List<String> categoryIds) {
        String cacheKey = tagTreeCacheKey(operatorId, categoryIds);
        Object cached = tagApplicationCachePort.getTagTreeCache(cacheKey, Object.class).orElseGet(() -> null);
        if (cached != null) {
            return (List<TagCategoryTagNodeAppDto>) cached;
        }
        List<TagCategoryTagNodeAppDto> tree = delegate.findTagTree(operatorId, categoryIds);
        tagApplicationCachePort.putTagTreeCache(cacheKey, tree);
        return tree;
    }

    private String tagTreeCacheKey(String operatorId, List<String> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return operatorId;
        }
        return operatorId + "|" + categoryIds.stream().sorted().collect(java.util.stream.Collectors.joining(","));
    }

    @Override
    public TagCategoryAppDto create(CreateTagCategoryAppDto command, String operatorId) {
        return delegate.create(command, operatorId);
    }

    @Override
    public TagCategoryAppDto update(UpdateTagCategoryAppDto command, String operatorId) {
        return delegate.update(command, operatorId);
    }

    @Override
    public TagCategoryAppDto findById(String id, String operatorId) {
        return delegate.findById(id, operatorId);
    }

    @Override
    public PageResult<TagCategoryAppDto> page(Pageable pageable, String keyword, String operatorId) {
        return delegate.page(pageable, keyword, operatorId);
    }

    @Override
    public void delete(String id, String operatorId) {
        delegate.delete(id, operatorId);
    }

}
