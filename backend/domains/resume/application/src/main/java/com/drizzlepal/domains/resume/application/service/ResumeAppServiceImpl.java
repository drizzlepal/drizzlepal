package com.drizzlepal.domains.resume.application.service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
import com.drizzlepal.domains.resume.application.model.ResumeQueryAppModel;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotBelongToUserExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 简历应用服务实现：主档 CRUD、分页与技能/项目关联替换，装配全程批量取数。 */
public class ResumeAppServiceImpl implements ResumeAppService, ApplicationService {

    /** 简历仓储。 */
    private final ResumeRepositoryDomainRepository resumeRepository;

    /** 技能仓储。 */
    private final SkillRepositoryDomainRepository skillRepository;

    /** 项目经历仓储。 */
    private final ProjectExperienceRepositoryDomainRepository projectRepository;

    /** 模板仓储。 */
    private final ResumeTemplateRepositoryDomainRepository templateRepository;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造简历应用服务。
     *
     * @param resumeRepository   简历仓储
     * @param skillRepository    技能仓储
     * @param projectRepository  项目经历仓储
     * @param templateRepository 模板仓储
     * @param domainLogger       领域日志
     */
    public ResumeAppServiceImpl(ResumeRepositoryDomainRepository resumeRepository,
            SkillRepositoryDomainRepository skillRepository,
            ProjectExperienceRepositoryDomainRepository projectRepository,
            ResumeTemplateRepositoryDomainRepository templateRepository, DomainLogger domainLogger) {
        this.resumeRepository = resumeRepository;
        this.skillRepository = skillRepository;
        this.projectRepository = projectRepository;
        this.templateRepository = templateRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ResumeAppDto create(CreateResumeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getTargetPosition(), null, command.getTemplateId(), command.getProfile(), List.of(), List.of());
        resume = resumeRepository.save(resume);
        domainLogger.trace(System.currentTimeMillis() - start, "创建简历",
                Map.of("resumeId", resume.getId().getValue(), "ownerId", ownerId, "name", resume.getName()));
        return detailResult(resume);
    }

    @Override
    public ResumeAppDto update(UpdateResumeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(command.getId(), ownerId);
        resume.setName(command.getName());
        resume.setTargetPosition(command.getTargetPosition());
        resume.setTemplateId(command.getTemplateId());
        resume.setProfileJson(command.getProfile());
        if (command.getStatus() != null) {
            resume.setStatus(command.getStatus());
        }
        resume = resumeRepository.save(resume);
        domainLogger.trace(System.currentTimeMillis() - start, "更新简历",
                Map.of("resumeId", resume.getId().getValue(), "ownerId", ownerId, "status", resume.getStatus().name()));
        return detailResult(resume);
    }

    @Override
    public ResumeAppDto findById(String id, String ownerId) {
        return detailResult(requireOwnedResume(id, ownerId));
    }

    @Override
    public PageResult<ResumeAppDto> page(ResumeQueryAppModel query, String ownerId) {
        PageResult<ResumeDomainAggregate> pageResult = resumeRepository.findPage(ownerId, query.getKeyword(),
                query.getStatus(), query.getPage(), query.getSize());
        return new PageResult<>(toResults(pageResult.getRecords()), pageResult.getTotal(), pageResult.getPage(),
                pageResult.getSize());
    }

    @Override
    public void delete(String id, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(id, ownerId);
        resumeRepository.deleteRelationsByResumeId(resume.getId().getValue());
        resumeRepository.deleteById(resume.getId());
        domainLogger.trace(System.currentTimeMillis() - start, "删除简历",
                Map.of("resumeId", resume.getId().getValue(), "ownerId", ownerId));
    }

    @Override
    public void replaceSkills(String resumeId, List<String> skillIds, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);
        resume.setSkillIds(skillIds);
        List<String> normalized = resume.getSkillIds();
        requireSkillsExist(normalized);
        resumeRepository.replaceSkills(resumeId, normalized);
        domainLogger.trace(System.currentTimeMillis() - start, "替换简历技能",
                Map.of("resumeId", resumeId, "skillCount", normalized.size()));
    }

    @Override
    public void replaceProjects(String resumeId, List<String> projectIds, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);
        resume.setProjectIds(projectIds);
        List<String> normalized = resume.getProjectIds();
        requireProjectsExist(normalized);
        resumeRepository.replaceProjects(resumeId, normalized);
        domainLogger.trace(System.currentTimeMillis() - start, "替换简历项目经历",
                Map.of("resumeId", resumeId, "projectCount", normalized.size()));
    }

    private ResumeDomainAggregate requireOwnedResume(String id, String ownerId) {
        ResumeDomainAggregate resume = resumeRepository.findById(new ResumeIdDomainValueObj(id))
                .orElseThrow(() -> new ResumeNotFoundExceptionDomainException(id));
        if (!resume.getOwnerId().equals(ownerId)) {
            throw new ResumeNotBelongToUserExceptionDomainException(id);
        }
        return resume;
    }

    private void requireSkillsExist(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return;
        }
        Set<String> found = skillRepository.findByIds(skillIds.stream().map(SkillIdDomainValueObj::new).toList())
                .stream().map(skill -> skill.getId().getValue()).collect(Collectors.toSet());
        for (String skillId : skillIds) {
            if (!found.contains(skillId)) {
                throw new SkillNotFoundExceptionDomainException(skillId);
            }
        }
    }

    private void requireProjectsExist(List<String> projectIds) {
        if (projectIds.isEmpty()) {
            return;
        }
        Set<String> found = projectRepository
                .findByIds(projectIds.stream().map(ProjectExperienceIdDomainValueObj::new).toList()).stream()
                .map(project -> project.getId().getValue()).collect(Collectors.toSet());
        for (String projectId : projectIds) {
            if (!found.contains(projectId)) {
                throw new ProjectExperienceNotFoundExceptionDomainException(projectId);
            }
        }
    }

    private ResumeAppDto detailResult(ResumeDomainAggregate resume) {
        return toResults(List.of(resume)).get(0);
    }

    private List<ResumeAppDto> toResults(List<ResumeDomainAggregate> resumes) {
        if (resumes.isEmpty()) {
            return List.of();
        }
        List<String> resumeIds = resumes.stream().map(resume -> resume.getId().getValue()).toList();
        Map<String, List<String>> skillIdIndex = resumeRepository.skillIdsByResumeIds(resumeIds);
        Map<String, List<String>> projectIdIndex = resumeRepository.projectIdsByResumeIds(resumeIds);
        List<String> allSkillIds = skillIdIndex.values().stream().flatMap(List::stream).distinct().toList();
        List<String> allProjectIds = projectIdIndex.values().stream().flatMap(List::stream).distinct().toList();
        Map<String, SkillDomainAggregate> skillIndex = toSkillIndex(allSkillIds);
        Map<String, List<String>> knowledgeIndex = skillRepository.knowledgeIdsBySkillIds(allSkillIds);
        Map<String, ProjectExperienceDomainAggregate> projectIndex = toProjectIndex(allProjectIds);
        Map<String, String> templateIndex = toTemplateNameIndex(resumes);
        return resumes.stream()
                .map(resume -> toResult(resume, skillIdIndex.getOrDefault(resume.getId().getValue(), List.of()),
                        projectIdIndex.getOrDefault(resume.getId().getValue(), List.of()), skillIndex, knowledgeIndex,
                        projectIndex, templateIndex))
                .toList();
    }

    private ResumeAppDto toResult(ResumeDomainAggregate resume, List<String> skillIds, List<String> projectIds,
            Map<String, SkillDomainAggregate> skillIndex, Map<String, List<String>> knowledgeIndex,
            Map<String, ProjectExperienceDomainAggregate> projectIndex, Map<String, String> templateIndex) {
        List<SkillAppDto> skills = skillIds
                .stream().map(skillIndex::get).filter(Objects::nonNull).map(skill -> ResultMapperAppAssembler
                        .toSkillResult(skill, knowledgeIndex.getOrDefault(skill.getId().getValue(), List.of())))
                .toList();
        List<ProjectAppDto> projects = projectIds.stream().map(projectIndex::get).filter(Objects::nonNull)
                .map(ResultMapperAppAssembler::toProjectResult).toList();
        String templateName = resume.getTemplateId() == null ? null : templateIndex.get(resume.getTemplateId());
        return new ResumeAppDto(resume.getId().getValue(), resume.getName(), resume.getTargetPosition(),
                resume.getStatus().name(), resume.getTemplateId(), templateName, resume.getProfileJson(), skills,
                projects, resume.getCreatedAt());
    }

    private Map<String, SkillDomainAggregate> toSkillIndex(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return Map.of();
        }
        return skillRepository.findByIds(skillIds.stream().map(SkillIdDomainValueObj::new).toList()).stream()
                .collect(Collectors.toMap(skill -> skill.getId().getValue(), Function.identity()));
    }

    private Map<String, ProjectExperienceDomainAggregate> toProjectIndex(List<String> projectIds) {
        if (projectIds.isEmpty()) {
            return Map.of();
        }
        return projectRepository.findByIds(projectIds.stream().map(ProjectExperienceIdDomainValueObj::new).toList())
                .stream().collect(Collectors.toMap(project -> project.getId().getValue(), Function.identity()));
    }

    private Map<String, String> toTemplateNameIndex(List<ResumeDomainAggregate> resumes) {
        List<String> templateIds = resumes.stream().map(ResumeDomainAggregate::getTemplateId).filter(Objects::nonNull)
                .distinct().toList();
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        List<ResumeTemplateIdDomainValueObj> ids = templateIds.stream().map(ResumeTemplateIdDomainValueObj::new)
                .toList();
        return templateRepository.findByIds(ids).stream()
                .collect(Collectors.toMap(template -> template.getId().getValue(),
                        ResumeTemplateDomainAggregate::getName, (first, second) -> first));
    }

}
