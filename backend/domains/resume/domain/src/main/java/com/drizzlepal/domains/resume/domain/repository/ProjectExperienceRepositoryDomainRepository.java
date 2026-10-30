package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;

/** 项目经历仓储：项目经历 CRUD 与属主查询。 */
public interface ProjectExperienceRepositoryDomainRepository extends DomainRepository {

    ProjectExperienceDomainAggregate save(ProjectExperienceDomainAggregate project);

    Optional<ProjectExperienceDomainAggregate> findById(ProjectExperienceIdDomainValueObj id);

    List<ProjectExperienceDomainAggregate> findByIds(List<ProjectExperienceIdDomainValueObj> ids);

    List<ProjectExperienceDomainAggregate> findByOwner(String ownerId);

    void deleteById(ProjectExperienceIdDomainValueObj id);

}
