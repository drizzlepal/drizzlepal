package com.drizzlepal.domains.tag.application.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagCommand;
import com.drizzlepal.domains.tag.application.dto.MergeTagCommand;
import com.drizzlepal.domains.tag.application.dto.TagResult;
import com.drizzlepal.domains.tag.application.dto.UpdateTagCommand;
import com.drizzlepal.domains.tag.application.port.TagApplicationCachePort;

/**
 * 标签管理服务缓存装饰器：单标签详情/批量查询走缓存（miss 委托真实服务并逐条回填）， 其余方法直通委托。失效由
 * {@link TagCachePortImpl} 在写路径触发。
 */
public class CachingTagAdminService implements TagAdminService {

    private final TagAdminService delegate;

    private final TagApplicationCachePort tagItemCachePort;

    /**
     * 构造标签管理服务缓存装饰器。
     *
     * @param delegate     真实标签管理服务
     * @param cacheManager 缓存管理器
     */
    public CachingTagAdminService(TagAdminService delegate, TagApplicationCachePort tagItemCachePort) {
        this.delegate = delegate;
        this.tagItemCachePort = tagItemCachePort;
    }

    @Override
    public TagResult create(CreateTagCommand command, String operatorId) {
        return delegate.create(command, operatorId);
    }

    @Override
    public TagResult update(UpdateTagCommand command, String operatorId) {
        return delegate.update(command, operatorId);
    }

    @Override
    public TagResult findById(String id, String operatorId) {
        TagResult cached = tagItemCachePort.get(itemKey(operatorId, id), TagResult.class).orElse(null);
        if (cached != null) {
            return cached;
        }
        TagResult loaded = delegate.findById(id, operatorId);
        tagItemCachePort.put(itemKey(operatorId, id), loaded);
        return loaded;
    }

    /** 元数据批量读：无操作者语义，直接透传（调用方聚合层已判定读权）。 */
    @Override
    public List<TagResult> findMetadataByIds(List<String> ids) {
        return delegate.findMetadataByIds(ids);
    }

    @Override
    public List<TagResult> findByIds(List<String> ids, String operatorId) {
        // 保持原语义：不存在的 id 静默跳过（与委托实现一致）
        Map<String, TagResult> resolved = new LinkedHashMap<>();
        List<String> misses = new ArrayList<>();
        for (String id : ids) {
            TagResult cached = tagItemCachePort.get(itemKey(operatorId, id), TagResult.class).orElse(null);
            if (cached != null) {
                resolved.put(id, cached);
            } else {
                misses.add(id);
            }
        }
        if (!misses.isEmpty()) {
            for (TagResult loaded : delegate.findByIds(misses, operatorId)) {
                tagItemCachePort.put(itemKey(operatorId, loaded.getId()), loaded);
                resolved.put(loaded.getId(), loaded);
            }
        }
        return ids.stream().filter(resolved::containsKey).map(resolved::get).toList();
    }

    @Override
    public PageResult<TagResult> page(Pageable pageable, String keyword, String categoryId, String operatorId) {
        return delegate.page(pageable, keyword, categoryId, operatorId);
    }

    @Override
    public void delete(String id, String operatorId) {
        delegate.delete(id, operatorId);
    }

    @Override
    public TagResult merge(MergeTagCommand command, String operatorId) {
        return delegate.merge(command, operatorId);
    }

    private String itemKey(String operatorId, String tagId) {
        return operatorId + ":" + tagId;
    }

}
