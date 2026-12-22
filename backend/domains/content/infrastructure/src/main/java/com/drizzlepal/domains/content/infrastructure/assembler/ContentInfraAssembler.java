package com.drizzlepal.domains.content.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.content.domain.model.aggregate.ContentDomainAggregate;
import com.drizzlepal.domains.content.domain.model.enums.ContentStatusDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.ContentTypeDomainEnum;
import com.drizzlepal.domains.content.domain.model.enums.VisibilityDomainEnum;
import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.content.domain.model.valueobject.ContentIdDomainValueObj;
import com.drizzlepal.domains.content.infrastructure.persistence.dataobject.ContentInfraDataObj;

@Component
public class ContentInfraAssembler implements InfrastructureAssembler {

    /**
     * 将内容数据对象转换为领域对象。
     *
     * @param dataObject
     *        内容数据对象
     * @return 内容领域对象
     */
    public ContentDomainAggregate toDomain(ContentInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        ContentDomainAggregate content = new ContentDomainAggregate(new ContentIdDomainValueObj(dataObject.getId()),
                dataObject.getOwnerId(), ContentTypeDomainEnum.valueOf(dataObject.getType()), dataObject.getTitle(),
                dataObject.getSummary(), dataObject.getBodyFormat(), dataObject.getBody(),
                ContentStatusDomainEnum.valueOf(dataObject.getStatus()),
                VisibilityDomainEnum.valueOf(dataObject.getVisibility()), dataObject.getCoverObjectKey());
        content.setHeatScore(dataObject.getHeatScore());
        content.setIdempotencyKey(dataObject.getIdempotencyKey());
        content.setContentHash(dataObject.getContentHash());
        content.setCreatedAt(dataObject.getCreatedAt());
        content.setUpdatedAt(dataObject.getUpdatedAt());
        content.setCreatedBy(dataObject.getCreatedBy());
        content.setUpdatedBy(dataObject.getUpdatedBy());
        content.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        content.setDeletedBy(dataObject.getDeletedBy());
        content.setDeletedAt(dataObject.getDeletedAt());
        return content;
    }

    /**
     * 将内容数据对象转换为领域对象并绑定标签。
     *
     * @param dataObject
     *        内容数据对象
     * @param tagIds
     *        标签 ID 列表
     * @return 内容领域对象
     */
    public ContentDomainAggregate toDomain(ContentInfraDataObj dataObject, List<String> tagIds) {
        ContentDomainAggregate content = toDomain(dataObject);
        if (content != null) {
            content.setTagIds(tagIds);
        }
        return content;
    }

    /**
     * 将内容领域对象转换为数据对象。
     *
     * @param content
     *        内容领域对象
     * @return 内容数据对象
     */
    public ContentInfraDataObj toDataObject(ContentDomainAggregate content) {
        ContentInfraDataObj dataObject = new ContentInfraDataObj();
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
        dataObject.setHeatScore(content.getHeatScore());
        dataObject.setIdempotencyKey(content.getIdempotencyKey());
        dataObject.setContentHash(content.getContentHash());
        return dataObject;
    }

}
