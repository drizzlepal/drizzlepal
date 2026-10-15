package com.drizzlepal.domains.resume.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;

/** 项目经历仓储：项目经历 CRUD 与属主查询。 */
public interface ProjectExperienceRepository extends DomainRepository {

    ProjectExperience save(ProjectExperience project);

    Optional<ProjectExperience> findById(ProjectExperienceId id);

    List<ProjectExperience> findByIds(List<ProjectExperienceId> ids);

    List<ProjectExperience> findByOwner(String ownerId);

    void deleteById(ProjectExperienceId id);

}
