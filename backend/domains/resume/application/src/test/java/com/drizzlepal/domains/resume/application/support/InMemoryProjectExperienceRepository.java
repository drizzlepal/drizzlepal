package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;

/** 内存替身项目经历仓储：供应用层单测使用（不落库）。 */
public class InMemoryProjectExperienceRepository implements ProjectExperienceRepositoryDomainRepository {

    private final Map<String, ProjectExperienceDomainAggregate> projects = new LinkedHashMap<>();

    @Override
    public ProjectExperienceDomainAggregate save(ProjectExperienceDomainAggregate project) {
        LocalDateTime now = LocalDateTime.now();
        if (project.getCreatedAt() == null) {
            project.setCreatedAt(now);
        }
        project.setUpdatedAt(now);
        projects.put(project.getId().getValue(), project);
        return project;
    }

    @Override
    public Optional<ProjectExperienceDomainAggregate> findById(ProjectExperienceIdDomainValueObj id) {
        return Optional.ofNullable(projects.get(id.getValue()));
    }

    @Override
    public List<ProjectExperienceDomainAggregate> findByIds(List<ProjectExperienceIdDomainValueObj> ids) {
        List<String> values = ids.stream().map(ProjectExperienceIdDomainValueObj::getValue).toList();
        return projects.values().stream().filter(project -> values.contains(project.getId().getValue())).toList();
    }

    @Override
    public List<ProjectExperienceDomainAggregate> findByOwner(String ownerId) {
        return projects.values().stream().filter(project -> project.getOwnerId().equals(ownerId)).toList();
    }

    @Override
    public void deleteById(ProjectExperienceIdDomainValueObj id) {
        projects.remove(id.getValue());
    }

}
