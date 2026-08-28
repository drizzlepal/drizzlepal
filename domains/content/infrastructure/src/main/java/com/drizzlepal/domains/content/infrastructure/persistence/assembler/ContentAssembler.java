package com.drizzlepal.domains.content.infrastructure.persistence.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.aggregate.Content;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatus;
import com.drizzlepal.domains.content.domain.model.enums.ContentType;
import com.drizzlepal.domains.content.domain.model.enums.Visibility;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentId;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentDO;

@Component
public class ContentAssembler implements InfrastructureAssembler {

    public Content toDomain(ContentDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        Content content = new Content(new ContentId(dataObject.getId()), dataObject.getOwnerId(),
                ContentType.valueOf(dataObject.getType()), dataObject.getTitle(), dataObject.getSummary(),
                dataObject.getBodyFormat(), dataObject.getBody(), ContentStatus.valueOf(dataObject.getStatus()),
                Visibility.valueOf(dataObject.getVisibility()), dataObject.getCoverObjectKey());
        content.setCreatedAt(dataObject.getCreatedAt());
        content.setUpdatedAt(dataObject.getUpdatedAt());
        content.setCreatedBy(dataObject.getCreatedBy());
        content.setUpdatedBy(dataObject.getUpdatedBy());
        content.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        content.setDeletedBy(dataObject.getDeletedBy());
        content.setDeletedAt(dataObject.getDeletedAt());
        return content;
    }

    public Content toDomain(ContentDO dataObject, List<String> tagIds) {
        Content content = toDomain(dataObject);
        if (content != null) {
            content.setTagIds(tagIds);
        }
        return content;
    }

    public ContentDO toDataObject(Content content) {
        ContentDO dataObject = new ContentDO();
        dataObject.setId(content.getId().getValue());
        dataObject.setOwnerId(content.getOwnerId());
        dataObject.setType(content.getType().name());
        dataObject.setTitle(content.getTitle());
        dataObject.setSummary(content.getSummary());
        dataObject.setBodyFormat(content.getBodyFormat());
        dataObject.setBody(content.getBody());
        dataObject.setStatus(content.getStatus().name());
        dataObject.setVisibility(content.getVisibility().name());
        dataObject.setCoverObjectKey(content.getCoverObjectKey());
        return dataObject;
    }

}
