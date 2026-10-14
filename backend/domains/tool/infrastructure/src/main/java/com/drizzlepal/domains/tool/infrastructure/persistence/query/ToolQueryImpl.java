package com.drizzlepal.domains.tool.infrastructure.persistence.query;

import java.util.List;

import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.tool.application.query.ToolQuery;
import com.drizzlepal.domains.tool.domain.exception.ToolNotFoundException;
import com.drizzlepal.domains.tool.domain.model.aggregate.Tool;
import com.drizzlepal.domains.tool.infrastructure.persistence.assembler.ToolAssembler;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolDO;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolMapper;
import com.drizzlepal.domains.tool.infrastructure.persistence.mapper.ToolTagMapper;

@Component
public class ToolQueryImpl implements ToolQuery {

    private final ToolMapper toolMapper;

    private final ToolTagMapper toolTagMapper;

    private final ToolAssembler toolAssembler;

    /**
     * 构造工具查询实现。
     *
     * @param toolMapper
     *        工具 Mapper
     * @param toolTagMapper
     *        工具标签关联 Mapper
     * @param toolAssembler
     *        工具装配器
     */
    public ToolQueryImpl(ToolMapper toolMapper, ToolTagMapper toolTagMapper, ToolAssembler toolAssembler) {
        this.toolMapper = toolMapper;
        this.toolTagMapper = toolTagMapper;
        this.toolAssembler = toolAssembler;
    }

    @Override
    public Tool findById(String id) {
        QueryWrapper<ToolDO> wrapper = new QueryWrapper<>();
        wrapper.eq("id", id);
        wrapper.eq("deleted", Boolean.FALSE);
        ToolDO dataObject = toolMapper.selectOne(wrapper);
        if (dataObject == null) {
            throw new ToolNotFoundException(id);
        }
        return toolAssembler.toDomain(dataObject, toolTagMapper.selectTagIdsByToolId(dataObject.getId()));
    }

    @Override
    public PageResult<Tool> findPage(int page, int size, String keyword, String category, boolean enabledOnly,
            List<String> tagIds) {
        Page<ToolDO> mpPage = new Page<>(page, size);
        QueryWrapper<ToolDO> wrapper = new QueryWrapper<>();
        wrapper.eq("deleted", Boolean.FALSE);
        if (enabledOnly) {
            wrapper.eq("enabled", Boolean.TRUE);
        }
        if (category != null && !category.isBlank()) {
            wrapper.eq("category", category);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(inner -> inner.like("name", keyword).or().like("code", keyword).or()
                    .like("description", keyword));
        }
        if (tagIds != null && !tagIds.isEmpty()) {
            List<String> toolIds = toolTagMapper.selectToolIdsByTagIds(tagIds);
            if (toolIds.isEmpty()) {
                return new PageResult<>(List.of(), 0, page, size);
            }
            wrapper.in("id", toolIds);
        }
        wrapper.orderByAsc("sort_order").orderByAsc("created_at");
        mpPage = toolMapper.selectPage(mpPage, wrapper);
        List<Tool> records = mpPage.getRecords().stream().map(dataObject -> toolAssembler.toDomain(dataObject,
                toolTagMapper.selectTagIdsByToolId(dataObject.getId()))).toList();
        return new PageResult<>(records, mpPage.getTotal(), page, size);
    }

}
