package com.drizzlepal.domains.content.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShare;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentShareDO;

@Component
public class ContentShareAssembler implements InfrastructureAssembler {

    public ContentShare toDomain(ContentShareDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentShare(dataObject.getToken(), dataObject.getContentId(), dataObject.getExpiresAt(),
                dataObject.getCreatedAt());
    }

    public ContentShareDO toDataObject(ContentShare share) {
        ContentShareDO dataObject = new ContentShareDO();
        dataObject.setToken(share.getToken());
        dataObject.setContentId(share.getContentId());
        dataObject.setExpiresAt(share.getExpiresAt());
        dataObject.setCreatedAt(share.getCreatedAt());
        return dataObject;
    }

}
