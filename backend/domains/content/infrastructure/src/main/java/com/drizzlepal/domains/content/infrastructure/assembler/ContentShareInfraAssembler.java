package com.drizzlepal.domains.content.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentShareDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentShareInfraDataObj;

@Component
public class ContentShareInfraAssembler implements InfrastructureAssembler {

    /**
     * 将内容分享数据对象转换为领域对象。
     *
     * @param dataObject
     *        内容分享数据对象
     * @return 内容分享领域对象
     */
    public ContentShareDomainValueObj toDomain(ContentShareInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        return new ContentShareDomainValueObj(dataObject.getToken(), dataObject.getContentId(),
                dataObject.getExpiresAt(), dataObject.getCreatedAt());
    }

    /**
     * 将内容分享领域对象转换为数据对象。
     *
     * @param share
     *        内容分享领域对象
     * @return 内容分享数据对象
     */
    public ContentShareInfraDataObj toDataObject(ContentShareDomainValueObj share) {
        ContentShareInfraDataObj dataObject = new ContentShareInfraDataObj();
        dataObject.setToken(share.getToken());
        dataObject.setContentId(share.getContentId());
        dataObject.setExpiresAt(share.getExpiresAt());
        dataObject.setCreatedAt(share.getCreatedAt());
        return dataObject;
    }

}
