package com.drizzlepal.domains.resume.application;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.command.CreateProjectCommand;
import com.drizzlepal.domains.resume.application.command.UpdateProjectCommand;
import com.drizzlepal.domains.resume.application.result.ProjectResult;
import com.drizzlepal.domains.resume.application.result.ResultMapper;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;

/** 项目经历应用服务实现：项目经历 CRUD 与属主列表。 */
public class ProjectServiceImpl extends AbstractApplicationService implements ProjectService {

    private final ProjectExperienceRepository projectRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造项目经历应用服务。
     *
     * @param projectRepository
     *        项目经历仓储
     * @param domainLogger
     *        领域日志
     */
    public ProjectServiceImpl(ProjectExperienceRepository projectRepository, DomainLogger domainLogger) {
        this.projectRepository = projectRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProjectResult create(CreateProjectCommand command, String ownerId) {
        ProjectExperience project = new ProjectExperience(new ProjectExperienceId(UUID.randomUUID().toString()),
                ownerId, command.getName(), command.getOrganization(), command.getRole(), command.getStartDate(),
                command.getEndDate(), command.getTechStack(), command.getHighlights(), command.getDescription());
        project = projectRepository.save(project);
        domainLogger.operation("创建项目经历 projectId={} ownerId={} name={}", project.getId().getValue(), ownerId,
                project.getName());
        return ResultMapper.toProjectResult(project);
    }

    @Override
    public ProjectResult update(UpdateProjectCommand command, String ownerId) {
        ProjectExperience project = requireOwnedProject(command.getId(), ownerId);
        project.setName(command.getName());
        project.setOrganization(command.getOrganization());
        project.setRole(command.getRole());
        project.setStartDate(command.getStartDate());
        project.setEndDate(command.getEndDate());
        project.setTechStack(command.getTechStack());
        project.setHighlights(command.getHighlights());
        project.setDescription(command.getDescription());
        project = projectRepository.save(project);
        domainLogger.operation("更新项目经历 projectId={} ownerId={} name={}", project.getId().getValue(), ownerId,
                project.getName());
        return ResultMapper.toProjectResult(project);
    }

    @Override
    public void delete(String id, String ownerId) {
        ProjectExperience project = requireOwnedProject(id, ownerId);
        projectRepository.deleteById(project.getId());
        domainLogger.operation("删除项目经历 projectId={} ownerId={}", project.getId().getValue(), ownerId);
    }

    @Override
    public List<ProjectResult> list(String ownerId) {
        return projectRepository.findByOwner(ownerId).stream().map(ResultMapper::toProjectResult).toList();
    }

    private ProjectExperience requireOwnedProject(String id, String ownerId) {
        ProjectExperience project = projectRepository.findById(new ProjectExperienceId(id))
                .orElseThrow(() -> new ProjectExperienceNotFoundException(id));
        if (!project.getOwnerId().equals(ownerId)) {
            throw new ProjectExperienceNotFoundException(id);
        }
        return project;
    }

}
