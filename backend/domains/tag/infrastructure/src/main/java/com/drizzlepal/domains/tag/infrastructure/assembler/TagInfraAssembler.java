package com.drizzlepal.domains.tag.infrastructure.assembler;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.tag.domain.model.aggregate.TagDomainAggregate;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryIdDomainValueObj;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagIdDomainValueObj;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagInfraDataObj;

@Component
public class TagInfraAssembler implements InfrastructureAssembler {

    /**
     * 将标签数据对象转换为领域模型（不含类别集合，类别由仓储经关联表装配）。
     *
     * @param dataObject
     *        标签数据对象
     * @return 标签领域模型
     */
    public TagDomainAggregate toDomain(TagInfraDataObj dataObject) {
        return toDomain(dataObject, Set.of());
    }

    /**
     * 将标签数据对象与类别标识集合转换为领域模型（别名/使用次数默认空，由仓储装配）。
     *
     * @param dataObject
     *        标签数据对象
     * @param categoryIds
     *        类别标识集合
     * @return 标签领域模型
     */
    public TagDomainAggregate toDomain(TagInfraDataObj dataObject, Set<TagCategoryIdDomainValueObj> categoryIds) {
        return toDomain(dataObject, categoryIds, Set.of(), 0);
    }

    /**
     * 将标签数据对象、类别标识集合与别名集合转换为领域模型。
     *
     * @param dataObject
     *        标签数据对象
     * @param categoryIds
     *        类别标识集合
     * @param aliases
     *        别名集合
     * @param usageCount
     *        使用次数
     * @return 标签领域模型
     */
    public TagDomainAggregate toDomain(TagInfraDataObj dataObject, Set<TagCategoryIdDomainValueObj> categoryIds,
            java.util.Set<String> aliases, int usageCount) {
        if (dataObject == null) {
            return null;
        }
        TagDomainAggregate tag = new TagDomainAggregate(new TagIdDomainValueObj(dataObject.getId()),
                dataObject.getName(), dataObject.getSlug(), dataObject.getColor(), dataObject.getDescription(),
                categoryIds);
        if (aliases != null) {
            tag.replaceAliases(aliases);
        }
        tag.setUsageCount(usageCount);
        tag.setCreatedAt(dataObject.getCreatedAt());
        tag.setUpdatedAt(dataObject.getUpdatedAt());
        tag.setCreatedBy(dataObject.getCreatedBy());
        tag.setUpdatedBy(dataObject.getUpdatedBy());
        tag.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        tag.setDeletedBy(dataObject.getDeletedBy());
        tag.setDeletedAt(dataObject.getDeletedAt());
        tag.setBuiltIn(Boolean.TRUE.equals(dataObject.getBuiltIn()));
        return tag;
    }

    /**
     * 将标签领域模型转换为数据对象（不含类别集合，类别由仓储写入关联表）。
     *
     * @param tag
     *        标签领域模型
     * @return 标签数据对象
     */
    public TagInfraDataObj toDataObject(TagDomainAggregate tag) {
        TagInfraDataObj dataObject = new TagInfraDataObj();
        dataObject.setId(tag.getId().getValue());
        dataObject.setName(tag.getName());
        dataObject.setSlug(tag.getSlug());
        dataObject.setColor(tag.getColor());
        dataObject.setDescription(tag.getDescription());
        dataObject.setBuiltIn(tag.isBuiltIn());
        dataObject.setUsageCount(tag.getUsageCount());
        return dataObject;
    }

    /**
     * 将类别标识集合转换为字符串值集合（供关联表写入）。
     *
     * @param categoryIds
     *        类别标识集合
     * @return 类别标识值集合
     */
    public Set<String> toCategoryIdValues(Set<TagCategoryIdDomainValueObj> categoryIds) {
        return categoryIds.stream().map(TagCategoryIdDomainValueObj::getValue).collect(Collectors.toSet());
    }

}
