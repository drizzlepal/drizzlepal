package com.drizzlepal.domains.tag.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.tag.domain.model.aggregate.Tag;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagCategoryId;
import com.drizzlepal.domains.tag.domain.model.valueobject.TagId;
import com.drizzlepal.domains.tag.infrastructure.persistence.dataobject.TagDO;

@Component
public class TagAssembler {

    public Tag toDomain(TagDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new Tag(new TagId(dataObject.getId()), dataObject.getName(),
                new TagCategoryId(dataObject.getCategoryId()), dataObject.getColor(), dataObject.getDescription());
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
