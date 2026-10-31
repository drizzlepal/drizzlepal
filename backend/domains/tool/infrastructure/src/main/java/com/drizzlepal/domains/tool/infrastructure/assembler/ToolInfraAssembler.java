package com.drizzlepal.domains.tool.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.tool.domain.model.aggregate.ToolDomainAggregate;
import com.drizzlepal.domains.tool.domain.model.enums.ToolCategoryDomainEnum;
import com.drizzlepal.domains.tool.domain.model.valueobject.ToolIdDomainValueObj;
import com.drizzlepal.domains.tool.infrastructure.persistence.dataobject.ToolInfraDataObj;

@Component
public class ToolInfraAssembler implements InfrastructureAssembler {

    /**
     * 数据对象转领域聚合。
     *
     * @param dataObject
     *        工具数据对象
     * @return 工具领域聚合，入参为空时返回 null
     */
    public ToolDomainAggregate toDomain(ToolInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        ToolDomainAggregate tool = new ToolDomainAggregate(new ToolIdDomainValueObj(dataObject.getId()),
                dataObject.getCode(), dataObject.getName(), dataObject.getDescription(),
                ToolCategoryDomainEnum.valueOf(dataObject.getCategory()), dataObject.getIcon(),
                Boolean.TRUE.equals(dataObject.getEnabled()),
                dataObject.getSortOrder() == null ? 0 : dataObject.getSortOrder(),
                Boolean.TRUE.equals(dataObject.getBuiltIn()), List.of());
        tool.setCreatedBy(dataObject.getCreatedBy());
        tool.setUpdatedBy(dataObject.getUpdatedBy());
        tool.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        tool.setDeletedBy(dataObject.getDeletedBy());
        tool.setCreatedAt(dataObject.getCreatedAt());
        tool.setUpdatedAt(dataObject.getUpdatedAt());
        tool.setDeletedAt(dataObject.getDeletedAt());
        return tool;
    }

    /**
     * 数据对象转领域聚合，并附加标签标识列表。
     *
     * @param dataObject
     *        工具数据对象
     * @param tagIds
     *        标签标识列表
     * @return 工具领域聚合
     */
    public ToolDomainAggregate toDomain(ToolInfraDataObj dataObject, List<String> tagIds) {
        ToolDomainAggregate tool = toDomain(dataObject);
        if (tool != null) {
            tool.setTagIds(tagIds);
        }
        return tool;
    }

    /**
     * 领域聚合转数据对象。
     *
     * @param tool
     *        工具领域聚合
     * @return 工具数据对象
     */
    public ToolInfraDataObj toDataObject(ToolDomainAggregate tool) {
        ToolInfraDataObj dataObject = new ToolInfraDataObj();
        dataObject.setId(tool.getId().getValue());
        dataObject.setCode(tool.getCode());
        dataObject.setName(tool.getName());
        dataObject.setDescription(tool.getDescription());
        dataObject.setCategory(tool.getCategory().name());
        dataObject.setIcon(tool.getIcon());
        dataObject.setEnabled(tool.isEnabled());
        dataObject.setSortOrder(tool.getSortOrder());
        dataObject.setBuiltIn(tool.isBuiltIn());
        return dataObject;
    }

}
