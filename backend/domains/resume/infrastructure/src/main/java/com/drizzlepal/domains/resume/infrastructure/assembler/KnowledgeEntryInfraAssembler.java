package com.drizzlepal.domains.resume.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.resume.domain.model.aggregate.KnowledgeEntryDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.KnowledgeEntryIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.KnowledgeEntryInfraDataObj;

/** 知识条目装配器：知识条目数据对象与领域对象互转。 */
@Component
public class KnowledgeEntryInfraAssembler implements InfrastructureAssembler {

    /**
     * 将知识条目数据对象转换为领域对象（不带技能关联）。
     *
     * @param dataObject
     *        知识条目数据对象
     * @return 知识条目领域对象
     */
    public KnowledgeEntryDomainAggregate toDomain(KnowledgeEntryInfraDataObj dataObject) {
        return toDomain(dataObject, List.of());
    }

    /**
     * 将知识条目数据对象转换为领域对象并绑定技能。
     *
     * @param dataObject
     *        知识条目数据对象
     * @param skillIds
     *        技能标识列表
     * @return 知识条目领域对象
     */
    public KnowledgeEntryDomainAggregate toDomain(KnowledgeEntryInfraDataObj dataObject, List<String> skillIds) {
        if (dataObject == null) {
            return null;
        }
        KnowledgeEntryDomainAggregate entry = new KnowledgeEntryDomainAggregate(
                new KnowledgeEntryIdDomainValueObj(dataObject.getId()), dataObject.getOwnerId(), dataObject.getTitle(),
                dataObject.getSummary(), dataObject.getBody(), dataObject.getBodyFormat(), skillIds);
        entry.setCreatedAt(dataObject.getCreatedAt());
        entry.setUpdatedAt(dataObject.getUpdatedAt());
        entry.setCreatedBy(dataObject.getCreatedBy());
        entry.setUpdatedBy(dataObject.getUpdatedBy());
        entry.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        entry.setDeletedBy(dataObject.getDeletedBy());
        entry.setDeletedAt(dataObject.getDeletedAt());
        return entry;
    }

    /**
     * 将知识条目领域对象转换为数据对象。
     *
     * @param entry
     *        知识条目领域对象
     * @return 知识条目数据对象
     */
    public KnowledgeEntryInfraDataObj toDataObject(KnowledgeEntryDomainAggregate entry) {
        KnowledgeEntryInfraDataObj dataObject = new KnowledgeEntryInfraDataObj();
        dataObject.setId(entry.getId().getValue());
        dataObject.setOwnerId(entry.getOwnerId());
        dataObject.setTitle(entry.getTitle());
        dataObject.setSummary(entry.getSummary());
        dataObject.setBody(entry.getBody());
        dataObject.setBodyFormat(entry.getBodyFormat());
        return dataObject;
    }

}
