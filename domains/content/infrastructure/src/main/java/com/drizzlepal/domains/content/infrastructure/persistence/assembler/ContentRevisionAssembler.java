package com.drizzlepal.domains.content.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevision;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentRevisionDO;

@Component
public class ContentRevisionAssembler implements InfrastructureAssembler {

    public ContentRevision toDomain(ContentRevisionDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentRevision(dataObject.getId(), dataObject.getContentId(), dataObject.getRevNo(),
                dataObject.getTitle(), dataObject.getSummary(), dataObject.getBody(), dataObject.getChangeNote(),
                dataObject.getUpdatedBy(), dataObject.getCreatedAt());
    }

    public ContentRevisionDO toDataObject(ContentRevision revision) {
        ContentRevisionDO dataObject = new ContentRevisionDO();
        dataObject.setId(revision.getId());
        dataObject.setContentId(revision.getContentId());
        dataObject.setRevNo(revision.getRevNo());
        dataObject.setTitle(revision.getTitle());
        dataObject.setSummary(revision.getSummary());
        dataObject.setBody(revision.getBody());
        dataObject.setChangeNote(revision.getChangeNote());
        dataObject.setUpdatedBy(revision.getUpdatedBy());
        dataObject.setCreatedAt(revision.getCreatedAt());
        return dataObject;
    }

}
