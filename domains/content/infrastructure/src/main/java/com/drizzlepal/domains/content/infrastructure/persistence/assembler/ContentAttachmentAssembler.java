package com.drizzlepal.domains.content.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKind;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachment;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentAttachmentDO;

@Component
public class ContentAttachmentAssembler implements InfrastructureAssembler {

    public ContentAttachment toDomain(ContentAttachmentDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentAttachment(dataObject.getId(), dataObject.getContentId(), dataObject.getObjectKey(),
                dataObject.getFileName(), dataObject.getMimeType(), dataObject.getSizeBytes(),
                ContentAttachmentKind.valueOf(dataObject.getKind()), dataObject.getWidth(), dataObject.getHeight(),
                dataObject.getExtractedText(), dataObject.getCreatedAt());
    }

    public ContentAttachmentDO toDataObject(ContentAttachment attachment) {
        ContentAttachmentDO dataObject = new ContentAttachmentDO();
        dataObject.setId(attachment.getId());
        dataObject.setContentId(attachment.getContentId());
        dataObject.setObjectKey(attachment.getObjectKey());
        dataObject.setFileName(attachment.getFileName());
        dataObject.setMimeType(attachment.getMimeType());
        dataObject.setSizeBytes(attachment.getSizeBytes());
        dataObject.setKind(attachment.getKind().name());
        dataObject.setWidth(attachment.getWidth());
        dataObject.setHeight(attachment.getHeight());
        dataObject.setExtractedText(attachment.getExtractedText());
        dataObject.setCreatedAt(attachment.getCreatedAt());
        return dataObject;
    }

}
