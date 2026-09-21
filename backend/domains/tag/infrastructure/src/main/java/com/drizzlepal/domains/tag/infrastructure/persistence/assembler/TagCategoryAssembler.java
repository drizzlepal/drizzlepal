package com.drizzlepal.domains.tag.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagCategory;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagCategoryDO;

@Component
public class TagCategoryAssembler implements InfrastructureAssembler {

    /**
     * 将标签类别数据对象转换为领域模型。
     *
     * @param dataObject
     *        标签类别数据对象
     * @return 标签类别领域模型
     */
    public TagCategory toDomain(TagCategoryDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        TagCategoryId parentId = dataObject.getParentId() == null ? null : new TagCategoryId(dataObject.getParentId());
        TagCategory category = new TagCategory(new TagCategoryId(dataObject.getId()), dataObject.getName(), parentId,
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
    public TagCategoryDO toDataObject(TagCategory category) {
        TagCategoryDO dataObject = new TagCategoryDO();
        dataObject.setId(category.getId().getValue());
        dataObject.setName(category.getName());
        dataObject.setParentId(category.getParentId() == null ? null : category.getParentId().getValue());
        dataObject.setSort(category.getSort());
        dataObject.setDescription(category.getDescription());
        dataObject.setBuiltIn(category.isBuiltIn());
        return dataObject;
    }

}
