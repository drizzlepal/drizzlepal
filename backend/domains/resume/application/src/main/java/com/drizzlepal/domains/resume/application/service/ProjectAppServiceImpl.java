package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.resume.application.dto.CreateProjectAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.UpdateProjectAppDto;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 项目经历应用服务实现：项目经历 CRUD 与属主列表。 */
public class ProjectAppServiceImpl implements ProjectAppService, ApplicationService {

    /** 项目经历仓储。 */
    private final ProjectExperienceRepositoryDomainRepository projectRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造项目经历应用服务。
     *
     * @param projectRepository 项目经历仓储
     * @param domainLogger      领域日志
     */
    public ProjectAppServiceImpl(ProjectExperienceRepositoryDomainRepository projectRepository,
            DomainLogger domainLogger) {
        this.projectRepository = projectRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ProjectAppDto create(CreateProjectAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ProjectExperienceDomainAggregate project = new ProjectExperienceDomainAggregate(
                new ProjectExperienceIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getOrganization(), command.getRole(), command.getStartDate(), command.getEndDate(),
                command.getTechStack(), command.getHighlights(), command.getDescription());
        project = projectRepository.save(project);
        domainLogger.trace(System.currentTimeMillis() - start, "创建项目经历",
                Map.of("projectId", project.getId().getValue(), "ownerId", ownerId, "name", project.getName()));
        return ResultMapperAppAssembler.toProjectResult(project);
    }

    @Override
    public ProjectAppDto update(UpdateProjectAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ProjectExperienceDomainAggregate project = requireOwnedProject(command.getId(), ownerId);
        project.setName(command.getName());
        project.setOrganization(command.getOrganization());
        project.setRole(command.getRole());
        project.setStartDate(command.getStartDate());
        project.setEndDate(command.getEndDate());
        project.setTechStack(command.getTechStack());
        project.setHighlights(command.getHighlights());
        project.setDescription(command.getDescription());
        project = projectRepository.save(project);
        domainLogger.trace(System.currentTimeMillis() - start, "更新项目经历",
                Map.of("projectId", project.getId().getValue(), "ownerId", ownerId, "name", project.getName()));
        return ResultMapperAppAssembler.toProjectResult(project);
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        ProjectExperienceDomainAggregate project = requireOwnedProject(id, ownerId);
        projectRepository.deleteById(project.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除项目经历",
                Map.of("projectId", project.getId().getValue(), "ownerId", ownerId));
    }

    @Override
    public List<ProjectAppDto> list(String ownerId) {
        return projectRepository.findByOwner(ownerId).stream().map(ResultMapperAppAssembler::toProjectResult).toList();
    }

    private ProjectExperienceDomainAggregate requireOwnedProject(String id, String ownerId) {
        ProjectExperienceDomainAggregate project = projectRepository.findById(new ProjectExperienceIdDomainValueObj(id))
                .orElseThrow(() -> new ProjectExperienceNotFoundExceptionDomainException(id));
        if (!project.getOwnerId().equals(ownerId)) {
            throw new ProjectExperienceNotFoundExceptionDomainException(id);
        }
        return project;
    }

}
