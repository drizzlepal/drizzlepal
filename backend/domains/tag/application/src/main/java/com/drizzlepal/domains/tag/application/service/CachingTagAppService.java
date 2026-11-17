package com.drizzlepal.domains.tag.application.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.tag.application.dto.CreateTagAppDto;
import com.drizzlepal.domains.tag.application.dto.MergeTagAppDto;
import com.drizzlepal.domains.tag.application.dto.TagAppDto;
import com.drizzlepal.domains.tag.application.dto.UpdateTagAppDto;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;

/**
 * 标签管理服务缓存装饰器：单标签详情/批量查询走缓存（miss 委托真实服务并逐条回填）， 其余方法直通委托。失效由
 * {@link TagCacheInfraPort} 在写路径触发。
 */
public class CachingTagAppService implements TagAppService {

    /** 真实标签管理服务。 */
    private final TagAppService delegate;

    /** 标签缓存端口。 */
    private final TagCacheAppPort tagItemCachePort;

    /**
     * 构造标签管理服务缓存装饰器。
     *
     * @param delegate     真实标签管理服务
     * @param cacheManager 缓存管理器
     */
    public CachingTagAppService(TagAppService delegate, TagCacheAppPort tagItemCachePort) {
        this.delegate = delegate;
        this.tagItemCachePort = tagItemCachePort;
    }

    @Override
    public TagAppDto create(CreateTagAppDto command, String operatorId) {
        return delegate.create(command, operatorId);
    }

    @Override
    public TagAppDto update(UpdateTagAppDto command, String operatorId) {
        return delegate.update(command, operatorId);
    }

    @Override
    public TagAppDto findById(String id, String operatorId) {
        TagAppDto cached = tagItemCachePort.get(itemKey(operatorId, id), TagAppDto.class).orElseGet(() -> null);
        if (cached != null) {
            return cached;
        }
        TagAppDto loaded = delegate.findById(id, operatorId);
        tagItemCachePort.put(itemKey(operatorId, id), loaded);
        return loaded;
    }

    /** 元数据批量读：无操作者语义，直接透传（调用方聚合层已判定读权）。 */
    @Override
    public List<TagAppDto> findMetadataByIds(List<String> ids) {
        return delegate.findMetadataByIds(ids);
    }

    @Override
    public List<TagAppDto> findByIds(List<String> ids, String operatorId) {
        // 保持原语义：不存在的 id 静默跳过（与委托实现一致）
        Map<String, TagAppDto> resolved = new LinkedHashMap<>();
        List<String> misses = new ArrayList<>();
        for (String id : ids) {
            TagAppDto cached = tagItemCachePort.get(itemKey(operatorId, id), TagAppDto.class).orElseGet(() -> null);
            if (cached != null) {
                resolved.put(id, cached);
            } else {
                misses.add(id);
            }
        }
        if (!misses.isEmpty()) {
            for (TagAppDto loaded : delegate.findByIds(misses, operatorId)) {
                tagItemCachePort.put(itemKey(operatorId, loaded.getId()), loaded);
                resolved.put(loaded.getId(), loaded);
            }
        }
        return ids.stream().filter(resolved::containsKey).map(resolved::get).toList();
    }

    @Override
    public PageResult<TagAppDto> page(Pageable pageable, String keyword, String categoryId, String operatorId) {
        return delegate.page(pageable, keyword, categoryId, operatorId);
    }

    @Override
    public void delete(String id, String operatorId) {
        delegate.delete(id, operatorId);
    }

    @Override
    public TagAppDto merge(MergeTagAppDto command, String operatorId) {
        return delegate.merge(command, operatorId);
    }

    @Override
    public int recalcUsageCounts(String operatorId) {
        return delegate.recalcUsageCounts(operatorId);
    }

    private String itemKey(String operatorId, String tagId) {
        return operatorId + ":" + tagId;
    }

}
