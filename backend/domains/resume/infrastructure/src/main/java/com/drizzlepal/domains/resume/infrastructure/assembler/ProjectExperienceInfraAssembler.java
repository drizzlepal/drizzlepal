package com.drizzlepal.domains.resume.infrastructure.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.infrastructure.persistence.dataobject.ProjectExperienceInfraDataObj;

/** 项目经历装配器：项目经历数据对象与领域对象互转。 */
@Component
public class ProjectExperienceInfraAssembler implements InfrastructureAssembler {

    /**
     * 将项目经历数据对象转换为领域对象。
     *
     * @param dataObject
     *        项目经历数据对象
     * @return 项目经历领域对象
     */
    public ProjectExperienceDomainAggregate toDomain(ProjectExperienceInfraDataObj dataObject) {
        if (dataObject == null) {
            return null;
        }
        ProjectExperienceDomainAggregate project = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj(dataObject.getId()), dataObject.getOwnerId(),
                dataObject.getName(), dataObject.getOrganization(), dataObject.getRole(), dataObject.getStartDate(),
                dataObject.getEndDate(), dataObject.getTechStack(), dataObject.getHighlights(),
                dataObject.getDescription());
        project.setCreatedAt(dataObject.getCreatedAt());
        project.setUpdatedAt(dataObject.getUpdatedAt());
        project.setCreatedBy(dataObject.getCreatedBy());
        project.setUpdatedBy(dataObject.getUpdatedBy());
        project.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        project.setDeletedBy(dataObject.getDeletedBy());
        project.setDeletedAt(dataObject.getDeletedAt());
        return project;
    }

    /**
     * 将项目经历领域对象转换为数据对象。
     *
     * @param project
     *        项目经历领域对象
     * @return 项目经历数据对象
     */
    public ProjectExperienceInfraDataObj toDataObject(ProjectExperienceDomainAggregate project) {
        ProjectExperienceInfraDataObj dataObject = new ProjectExperienceInfraDataObj();
        dataObject.setId(project.getId().getValue());
        dataObject.setOwnerId(project.getOwnerId());
        dataObject.setName(project.getName());
        dataObject.setOrganization(project.getOrganization());
        dataObject.setRole(project.getRole());
        dataObject.setStartDate(project.getStartDate());
        dataObject.setEndDate(project.getEndDate());
        dataObject.setTechStack(project.getTechStack());
        dataObject.setHighlights(project.getHighlights());
        dataObject.setDescription(project.getDescription());
        return dataObject;
    }

}
