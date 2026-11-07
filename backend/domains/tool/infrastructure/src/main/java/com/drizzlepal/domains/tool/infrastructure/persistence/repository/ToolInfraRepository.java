package com.drizzlepal.domains.tool.infrastructure.persistence.repository;

import com.drizzlepal.domains.common.infrastructure.persistence.repository.InfrastructureRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.domain.repository.ToolRepositoryDomainRepository;
import com.drizzlepal.domains.tool.infrastructure.assembler.ToolInfraAssembler;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolInfraDataObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolTagRelationInfraDataObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolInfraMapper;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagInfraMapper;

@Repository
public class ToolInfraRepository extends BaseMybatisPlusRepository<ToolInfraMapper, ToolInfraDataObj>
        implements ToolRepositoryDomainRepository, InfrastructureRepository {

    /** 工具装配器。 */
    private final ToolInfraAssembler toolAssembler;

    /** 工具标签关联持久化映射器。 */
    private final ToolTagInfraMapper toolTagMapper;

    /** 令牌上下文提供者，用于获取当前操作人。 */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造工具仓储实现。
     *
     * @param toolMapper           工具 Mapper
     * @param toolAssembler        工具装配器
     * @param toolTagMapper        工具标签关联 Mapper
     * @param tokenContextProvider 令牌上下文提供者
     */
    public ToolInfraRepository(ToolInfraMapper toolMapper, ToolInfraAssembler toolAssembler,
            ToolTagInfraMapper toolTagMapper, TokenContextProvider tokenContextProvider) {
        super(toolMapper);
        this.toolAssembler = toolAssembler;
        this.toolTagMapper = toolTagMapper;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public ToolDomainAggregate save(ToolDomainAggregate tool) {
        saveOrUpdate(toolAssembler.toDataObject(tool));
        replaceTags(tool.getId().getValue(), tool.getTagIds());
        return tool;
    }

    @Override
    public Optional<ToolDomainAggregate> findById(ToolIdDomainValueObj id) {
        return findActiveById(id.getValue()).map(dataObject -> toolAssembler.toDomain(dataObject,
                toolTagMapper.selectTagIdsByToolId(dataObject.getId())));
    }

    @Override
    public Optional<ToolDomainAggregate> findByCode(String code) {
        QueryWrapper<ToolInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("code", code);
        wrapper.eq("deleted", Boolean.FALSE);
        ToolInfraDataObj dataObject = mapper.selectOne(wrapper);
        return Optional.ofNullable(dataObject)
                .map(item -> toolAssembler.toDomain(item, toolTagMapper.selectTagIdsByToolId(item.getId())));
    }

    @Override
    public void deleteById(ToolIdDomainValueObj id) {
        findById(id).ifPresent(tool -> {
            tool.markDeleted(tokenContextProvider.getUserId().orElseGet(() -> null));
            ToolInfraDataObj dataObject = new ToolInfraDataObj();
            dataObject.setId(tool.getId().getValue());
            dataObject.setDeletedBy(tool.getDeletedBy());
            dataObject.setDeletedAt(tool.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    public boolean existsByCode(String code, String excludeId) {
        QueryWrapper<ToolInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("code", code);
        wrapper.eq("deleted", Boolean.FALSE);
        if (excludeId != null && !excludeId.isBlank()) {
            wrapper.ne("id", excludeId);
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public List<String> findToolIdsByTagIds(List<String> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        return toolTagMapper.selectToolIdsByTagIds(tagIds);
    }

    @Override
    public long countByTagId(String tagId) {
        return toolTagMapper.countByTagId(tagId);
    }

    @Override
    public void remapTagId(String fromTagId, String toTagId) {
        toolTagMapper.remapTagId(fromTagId, toTagId);
    }

    private void replaceTags(String toolId, List<String> tagIds) {
        toolTagMapper.deleteByToolId(toolId);
        LocalDateTime now = LocalDateTime.now();
        for (String tagId : tagIds) {
            ToolTagRelationInfraDataObj relation = new ToolTagRelationInfraDataObj();
            relation.setToolId(toolId);
            relation.setTagId(tagId);
            relation.setCreatedAt(now);
            toolTagMapper.insert(relation);
        }
    }

    @Override
    protected void beforeCreate(ToolInfraDataObj current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElseGet(() -> null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(ToolInfraDataObj existed, ToolInfraDataObj current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElseGet(() -> null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
        current.setBuiltIn(existed.getBuiltIn());
    }

    @Override
    public PageResult<ToolDomainAggregate> findPage(int page, int size, String keyword, String category,
            boolean enabledOnly, List<String> tagIds) {
        Page<ToolInfraDataObj> mpPage = new Page<>(page, size);
        QueryWrapper<ToolInfraDataObj> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (enabledOnly) {
            wrapper.eq("enabled", Boolean.TRUE);
        }
        if (category != null && !category.isBlank()) {
            wrapper.eq("category", category);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(
                    inner -> inner.like("name", keyword).or().like("code", keyword).or().like("description", keyword));
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> toolIds = toolTagMapper.selectToolIdsByTagIds(tagIds);
            if (toolIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size);
            }
            wrapper.in("id", toolIds);
        }
        wrapper.orderByAsc("sort_order").orderByAsc("created_at");
        mpPage = mapper.selectPage(mpPage, wrapper);
        List<ToolDomainAggregate> records = mpPage.getRecords().stream().map(dataObject -> toolAssembler
                .toDomain(dataObject, toolTagMapper.selectTagIdsByToolId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
