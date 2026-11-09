package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;

/** 项目经历仓储：项目经历 CRUD 与属主查询。 */
public interface ProjectExperienceRepositoryDomainRepository extends DomainRepository {

    /** 保存项目经历。 */
    ProjectExperienceDomainAggregate save(ProjectExperienceDomainAggregate project);

    /** 按 ID 查找项目经历。 */
    Optional<ProjectExperienceDomainAggregate> findById(ProjectExperienceIdDomainValueObj id);

    /** 按 ID 批量查找项目经历。 */
    List<ProjectExperienceDomainAggregate> findByIds(List<ProjectExperienceIdDomainValueObj> ids);

    /** 按所属用户查找项目经历列表。 */
    List<ProjectExperienceDomainAggregate> findByOwner(String ownerId);

    /** 按 ID 删除项目经历。 */
    void deleteById(ProjectExperienceIdDomainValueObj id);

}
