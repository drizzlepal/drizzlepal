package com.drizzlepal.domains.resume.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeTemplateInfraDataObj;

/** 简历模板装配器：模板数据对象与领域对象互转。 */
@Component
public class ResumeTemplateInfraAssembler implements InfrastructureAssembler {

    /**
     * 将模板数据对象转换为领域对象。
     *
     * @param dataObject
     *        模板数据对象
     * @return 模板领域对象
     */
    public ResumeTemplateDomainAggregate toDomain(ResumeTemplateInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        ResumeTemplateDomainAggregate template = new ResumeTemplateDomainAggregate(
                new ResumeTemplateIdDomainValueObj(dataObject.getId()), dataObject.getOwnerId(), dataObject.getName(),
                dataObject.getDescription(), dataObject.getLayoutJson(), Boolean.TRUE.equals(dataObject.getBuiltin()));
        template.setCreatedAt(dataObject.getCreatedAt());
        template.setUpdatedAt(dataObject.getUpdatedAt());
        template.setCreatedBy(dataObject.getCreatedBy());
        template.setUpdatedBy(dataObject.getUpdatedBy());
        template.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        template.setDeletedBy(dataObject.getDeletedBy());
        template.setDeletedAt(dataObject.getDeletedAt());
        return template;
    }

    /**
     * 将模板领域对象转换为数据对象。
     *
     * @param template
     *        模板领域对象
     * @return 模板数据对象
     */
    public ResumeTemplateInfraDataObj toDataObject(ResumeTemplateDomainAggregate template) {
        ResumeTemplateInfraDataObj dataObject = new ResumeTemplateInfraDataObj();
        dataObject.setId(template.getId().getValue());
        dataObject.setOwnerId(template.getOwnerId());
        dataObject.setName(template.getName());
        dataObject.setDescription(template.getDescription());
        dataObject.setLayoutJson(template.getLayoutJson());
        dataObject.setBuiltin(template.isBuiltin());
        return dataObject;
    }

}
