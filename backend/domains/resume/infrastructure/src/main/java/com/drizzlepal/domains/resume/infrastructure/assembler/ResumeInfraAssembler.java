package com.drizzlepal.domains.resume.infrastructure.assembler;

import java.util.List;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeStatusDomainEnum;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ResumeInfraDataObj;

/** 简历装配器：简历数据对象与领域对象互转。 */
@Component
public class ResumeInfraAssembler implements InfrastructureAssembler {

    /**
     * 将简历数据对象转换为领域对象（不带技能/项目关联）。
     *
     * @param dataObject
     *        简历数据对象
     * @return 简历领域对象
     */
    public ResumeDomainAggregate toDomain(ResumeInfraDataObj dataObject) {
        return toDomain(dataObject, List.of(), List.of());
    }

    /**
     * 将简历数据对象转换为领域对象并绑定技能与项目经历。
     *
     * @param dataObject
     *        简历数据对象
     * @param skillIds
     *        技能标识列表
     * @param projectIds
     *        项目经历标识列表
     * @return 简历领域对象
     */
    public ResumeDomainAggregate toDomain(ResumeInfraDataObj dataObject, List<String> skillIds,
            List<String> projectIds) {
        if (dataObject == null) {
            return null;
        }
        ResumeDomainAggregate resume = new ResumeDomainAggregate(new ResumeIdDomainValueObj(dataObject.getId()),
                dataObject.getOwnerId(), dataObject.getName(), dataObject.getTargetPosition(),
                toStatus(dataObject.getStatus()), dataObject.getTemplateId(), dataObject.getProfileJson(), skillIds,
                projectIds);
        resume.setCreatedAt(dataObject.getCreatedAt());
        resume.setUpdatedAt(dataObject.getUpdatedAt());
        resume.setCreatedBy(dataObject.getCreatedBy());
        resume.setUpdatedBy(dataObject.getUpdatedBy());
        resume.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        resume.setDeletedBy(dataObject.getDeletedBy());
        resume.setDeletedAt(dataObject.getDeletedAt());
        return resume;
    }

    /**
     * 将简历领域对象转换为数据对象。
     *
     * @param resume
     *        简历领域对象
     * @return 简历数据对象
     */
    public ResumeInfraDataObj toDataObject(ResumeDomainAggregate resume) {
        ResumeInfraDataObj dataObject = new ResumeInfraDataObj();
        dataObject.setId(resume.getId().getValue());
        dataObject.setOwnerId(resume.getOwnerId());
        dataObject.setName(resume.getName());
        dataObject.setTargetPosition(resume.getTargetPosition());
        dataObject.setStatus(resume.getStatus().name());
        dataObject.setTemplateId(resume.getTemplateId());
        dataObject.setProfileJson(resume.getProfileJson());
        return dataObject;
    }

    private ResumeStatusDomainEnum toStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        return ResumeStatusDomainEnum.valueOf(status);
    }

}
