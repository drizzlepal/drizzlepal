package com.drizzlepal.domains.tag.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;

@Component
public class TagAssembler implements InfrastructureAssembler {

    public Tag toDomain(TagDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        Tag tag = new Tag(new TagId(dataObject.getId()), dataObject.getName(),
                new TagCategoryId(dataObject.getCategoryId()), dataObject.getColor(), dataObject.getDescription());
        tag.setCreatedAt(dataObject.getCreatedAt());
        tag.setUpdatedAt(dataObject.getUpdatedAt());
        tag.setCreatedBy(dataObject.getCreatedBy());
        tag.setUpdatedBy(dataObject.getUpdatedBy());
        tag.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        tag.setDeletedBy(dataObject.getDeletedBy());
        tag.setDeletedAt(dataObject.getDeletedAt());
        return tag;
    }

    public TagDO toDataObject(Tag tag) {
        TagDO dataObject = new TagDO();
        dataObject.setId(tag.getId().getValue());
        dataObject.setName(tag.getName());
        dataObject.setCategoryId(tag.getCategoryId().getValue());
        dataObject.setColor(tag.getColor());
        dataObject.setDescription(tag.getDescription());
        return dataObject;
    }

}
