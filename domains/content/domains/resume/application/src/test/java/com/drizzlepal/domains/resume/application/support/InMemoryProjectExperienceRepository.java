package com.drizzlepal.domains.resume.application.support;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;

/** 内存替身项目经历仓储：供应用层单测使用（不落库）。 */
public class InMemoryProjectExperienceRepository implements ProjectExperienceRepository {

    private final Map<String, ProjectExperience> projects = new LinkedHashMap<>();

    @Override
    public ProjectExperience save(ProjectExperience project) {
        LocalDateTime now = LocalDateTime.now();
        if (project.getCreatedAt() == null) {
            project.setCreatedAt(now);
        }
        project.setUpdatedAt(now);
        projects.put(project.getId().getValue(), project);
        return project;
    }

    @Override
    public Optional<ProjectExperience> findById(ProjectExperienceId id) {
        return Optional.ofNullable(projects.get(id.getValue()));
    }

    @Override
    public List<ProjectExperience> findByIds(List<ProjectExperienceId> ids) {
        List<String> values = ids.stream().map(ProjectExperienceId::getValue).toList();
        return projects.values().stream().filter(project -> values.contains(project.getId().getValue())).toList();
    }

    @Override
    public List<ProjectExperience> findByOwner(String ownerId) {
        return projects.values().stream().filter(project -> project.getOwnerId().equals(ownerId)).toList();
    }

    @Override
    public void deleteById(ProjectExperienceId id) {
        projects.remove(id.getValue());
    }

}
