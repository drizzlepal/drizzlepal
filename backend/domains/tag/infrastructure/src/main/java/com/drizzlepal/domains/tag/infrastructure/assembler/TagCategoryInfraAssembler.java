package com.drizzlepal.domains.tag.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategoryDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryInfraDataObj;

@Component
public class TagCategoryInfraAssembler implements InfrastructureAssembler {

    /**
     * 将标签类别数据对象转换为领域模型。
     *
     * @param dataObject
     *        标签类别数据对象
     * @return 标签类别领域模型
     */
    public TagCategoryDomainAggregate toDomain(TagCategoryInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        TagCategoryIdDomainValueObj parentId = dataObject.getParentId() == null
                ? null
                : new TagCategoryIdDomainValueObj(dataObject.getParentId());
        TagCategoryDomainAggregate category = new TagCategoryDomainAggregate(
                new TagCategoryIdDomainValueObj(dataObject.getId()), dataObject.getName(), parentId,
                dataObject.getSort(), dataObject.getDescription());
        category.setCreatedAt(dataObject.getCreatedAt());
        category.setUpdatedAt(dataObject.getUpdatedAt());
        category.setCreatedBy(dataObject.getCreatedBy());
        category.setUpdatedBy(dataObject.getUpdatedBy());
        category.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        category.setDeletedBy(dataObject.getDeletedBy());
        category.setDeletedAt(dataObject.getDeletedAt());
        category.setBuiltIn(Boolean.TRUE.equals(dataObject.getBuiltIn()));
        return category;
    }

    /**
     * 将标签类别领域模型转换为数据对象。
     *
     * @param category
     *        标签类别领域模型
     * @return 标签类别数据对象
     */
    public TagCategoryInfraDataObj toDataObject(TagCategoryDomainAggregate category) {
        TagCategoryInfraDataObj dataObject = new TagCategoryInfraDataObj();
        dataObject.setId(category.getId().getValue());
        dataObject.setName(category.getName());
        dataObject.setParentId(category.getParentId() == null ? null : category.getParentId().getValue());
        dataObject.setSort(category.getSort());
        dataObject.setDescription(category.getDescription());
        dataObject.setBuiltIn(category.isBuiltIn());
        return dataObject;
    }

}
