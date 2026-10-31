package com.drizzlepal.domains.content.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentRevisionDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentRevisionInfraDataObj;

@Component
public class ContentRevisionInfraAssembler implements InfrastructureAssembler {

    /**
     * 将内容修订数据对象转换为领域对象。
     *
     * @param dataObject
     *        内容修订数据对象
     * @return 内容修订领域对象
     */
    public ContentRevisionDomainValueObj toDomain(ContentRevisionInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentRevisionDomainValueObj(dataObject.getId(), dataObject.getContentId(), dataObject.getRevNo(),
                dataObject.getTitle(), dataObject.getSummary(), dataObject.getBody(), dataObject.getChangeNote(),
                dataObject.getUpdatedBy(), dataObject.getCreatedAt());
    }

    /**
     * 将内容修订领域对象转换为数据对象。
     *
     * @param revision
     *        内容修订领域对象
     * @return 内容修订数据对象
     */
    public ContentRevisionInfraDataObj toDataObject(ContentRevisionDomainValueObj revision) {
        ContentRevisionInfraDataObj dataObject = new ContentRevisionInfraDataObj();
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
