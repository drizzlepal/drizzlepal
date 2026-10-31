package com.drizzlepal.domains.content.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.enums.ContentAttachmentKindDomainEnum;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentAttachmentDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentAttachmentInfraDataObj;

@Component
public class ContentAttachmentInfraAssembler implements InfrastructureAssembler {

    /**
     * 将内容附件数据对象转换为领域对象。
     *
     * @param dataObject
     *        内容附件数据对象
     * @return 内容附件领域对象
     */
    public ContentAttachmentDomainValueObj toDomain(ContentAttachmentInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentAttachmentDomainValueObj(dataObject.getId(), dataObject.getContentId(),
                dataObject.getObjectKey(), dataObject.getFileName(), dataObject.getMimeType(),
                dataObject.getSizeBytes(), ContentAttachmentKindDomainEnum.valueOf(dataObject.getKind()),
                dataObject.getWidth(), dataObject.getHeight(), dataObject.getExtractedText(), dataObject.getCreatedAt(),
                dataObject.getArchived(), dataObject.getArchivedAt(), dataObject.getPurgeAt());
    }

    /**
     * 将内容附件领域对象转换为数据对象。
     *
     * @param attachment
     *        内容附件领域对象
     * @return 内容附件数据对象
     */
    public ContentAttachmentInfraDataObj toDataObject(ContentAttachmentDomainValueObj attachment) {
        ContentAttachmentInfraDataObj dataObject = new ContentAttachmentInfraDataObj();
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
        dataObject.setArchived(attachment.getArchived());
        dataObject.setArchivedAt(attachment.getArchivedAt());
        dataObject.setPurgeAt(attachment.getPurgeAt());
        return dataObject;
    }

}
