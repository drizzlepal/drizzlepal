package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 项目经历应用服务实现：项目经历 CRUD 与属主列表。 */
public class ProjectAppServiceImpl implements ProjectAppService, ApplicationService {

    private final ProjectExperienceRepository projectRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造项目经历应用服务。
     *
     * @param projectRepository 项目经历仓储
     * @param domainLogger      领域日志
     */
    public ProjectAppServiceImpl(ProjectExperienceRepository projectRepository, DomainLogger domainLogger) {
        this.projectRepository = projectRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProjectAppDto create(CreateProjectAppDto command, String ownerId) {
        ProjectExperience project = new ProjectExperience(new ProjectExperienceId(UUID.randomUUID().toString()),
                ownerId, command.getName(), command.getOrganization(), command.getRole(), command.getStartDate(),
                command.getEndDate(), command.getTechStack(), command.getHighlights(), command.getDescription());
        project = projectRepository.save(project);
        domainLogger.operation("创建项目经历 projectId={} ownerId={} name={}", project.getId().getValue(), ownerId,
                project.getName());
        return ResultMapperAppAssembler.toProjectResult(project);
    }

    @Override
    public ProjectAppDto update(UpdateProjectAppDto command, String ownerId) {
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
        return ResultMapperAppAssembler.toProjectResult(project);
    }

    @Override
    public void delete(String id, String ownerId) {
        ProjectExperience project = requireOwnedProject(id, ownerId);
        projectRepository.deleteById(project.getId());
        domainLogger.operation("删除项目经历 projectId={} ownerId={}", project.getId().getValue(), ownerId);
    }

    @Override
    public List<ProjectAppDto> list(String ownerId) {
        return projectRepository.findByOwner(ownerId).stream().map(ResultMapperAppAssembler::toProjectResult).toList();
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
