package com.drizzlepal.domains.resume.application;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.resume.application.command.CreateResumeCommand;
import com.drizzlepal.domains.resume.application.command.UpdateResumeCommand;
import com.drizzlepal.domains.resume.application.query.ResumeQuery;
import com.drizzlepal.domains.resume.application.result.ProjectResult;
import com.drizzlepal.domains.resume.application.result.ResumeResult;
import com.drizzlepal.domains.resume.application.result.ResultMapper;
import com.drizzlepal.domains.resume.application.result.SkillResult;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundException;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotBelongToUserException;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotFoundException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperience;
import com.drizzlepal.domains.resume.domain.model.aggregate.Resume;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplate;
import com.drizzlepal.domains.resume.domain.model.aggregate.Skill;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceId;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeId;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateId;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillId;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 简历应用服务实现：主档 CRUD、分页与技能/项目关联替换，装配全程批量取数。 */
public class ResumeServiceImpl extends AbstractApplicationService implements ResumeService {

    private final ResumeRepository resumeRepository;

    private final SkillRepository skillRepository;

    private final ProjectExperienceRepository projectRepository;

    private final ResumeTemplateRepository templateRepository;

    private final DomainLogger domainLogger;

    /**
     * 构造简历应用服务。
     *
     * @param resumeRepository
     *        简历仓储
     * @param skillRepository
     *        技能仓储
     * @param projectRepository
     *        项目经历仓储
     * @param templateRepository
     *        模板仓储
     * @param domainLogger
     *        领域日志
     */
    public ResumeServiceImpl(ResumeRepository resumeRepository, SkillRepository skillRepository,
            ProjectExperienceRepository projectRepository, ResumeTemplateRepository templateRepository,
            DomainLogger domainLogger) {
        this.resumeRepository = resumeRepository;
        this.skillRepository = skillRepository;
        this.projectRepository = projectRepository;
        this.templateRepository = templateRepository;
        this.domainLogger = domainLogger;
    }

    @Override
    public ResumeResult create(CreateResumeCommand command, String ownerId) {
        Resume resume = new Resume(new ResumeId(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getTargetPosition(), null, command.getTemplateId(), command.getProfile(),
                List.of(), List.of());
        resume = resumeRepository.save(resume);
        domainLogger.operation("创建简历 resumeId={} ownerId={} name={}", resume.getId().getValue(), ownerId,
                resume.getName());
        return detailResult(resume);
    }

    @Override
    public ResumeResult update(UpdateResumeCommand command, String ownerId) {
        Resume resume = requireOwnedResume(command.getId(), ownerId);
        resume.setName(command.getName());
        resume.setTargetPosition(command.getTargetPosition());
        resume.setTemplateId(command.getTemplateId());
        resume.setProfileJson(command.getProfile());
        if (command.getStatus() != null) {
            resume.setStatus(command.getStatus());
        }
        resume = resumeRepository.save(resume);
        domainLogger.operation("更新简历 resumeId={} ownerId={} status={}", resume.getId().getValue(), ownerId,
                resume.getStatus().name());
        return detailResult(resume);
    }

    @Override
    public ResumeResult findById(String id, String ownerId) {
        return detailResult(requireOwnedResume(id, ownerId));
    }

    @Override
    public PageResult<ResumeResult> page(ResumeQuery query, String ownerId) {
        PageResult<Resume> pageResult = resumeRepository.findPage(ownerId, query.getKeyword(), query.getStatus(),
                query.getPage(), query.getSize());
        return new PageResult<>(toResults(pageResult.getRecords()), pageResult.getTotal(), pageResult.getPage(),
                pageResult.getSize());
    }

    @Override
    public void delete(String id, String ownerId) {
        Resume resume = requireOwnedResume(id, ownerId);
        resumeRepository.deleteRelationsByResumeId(resume.getId().getValue());
        resumeRepository.deleteById(resume.getId());
        domainLogger.operation("删除简历 resumeId={} ownerId={}", resume.getId().getValue(), ownerId);
    }

    @Override
    public void replaceSkills(String resumeId, List<String> skillIds, String ownerId) {
        Resume resume = requireOwnedResume(resumeId, ownerId);
        resume.setSkillIds(skillIds);
        List<String> normalized = resume.getSkillIds();
        requireSkillsExist(normalized);
        resumeRepository.replaceSkills(resumeId, normalized);
        domainLogger.operation("替换简历技能 resumeId={} skillCount={}", resumeId, normalized.size());
    }

    @Override
    public void replaceProjects(String resumeId, List<String> projectIds, String ownerId) {
        Resume resume = requireOwnedResume(resumeId, ownerId);
        resume.setProjectIds(projectIds);
        List<String> normalized = resume.getProjectIds();
        requireProjectsExist(normalized);
        resumeRepository.replaceProjects(resumeId, normalized);
        domainLogger.operation("替换简历项目经历 resumeId={} projectCount={}", resumeId, normalized.size());
    }

    private Resume requireOwnedResume(String id, String ownerId) {
        Resume resume = resumeRepository.findById(new ResumeId(id))
                .orElseThrow(() -> new ResumeNotFoundException(id));
        if (!resume.getOwnerId().equals(ownerId)) {
            throw new ResumeNotBelongToUserException(id);
        }
        return resume;
    }

    private void requireSkillsExist(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return;
        }
        Set<String> found = skillRepository.findByIds(skillIds.stream().map(SkillId::new).toList()).stream()
                .map(skill -> skill.getId().getValue()).collect(Collectors.toSet());
        for (String skillId : skillIds) {
            if (!found.contains(skillId)) {
                throw new SkillNotFoundException(skillId);
            }
        }
    }

    private void requireProjectsExist(List<String> projectIds) {
        if (projectIds.isEmpty()) {
            return;
        }
        Set<String> found = projectRepository.findByIds(projectIds.stream().map(ProjectExperienceId::new).toList())
                .stream().map(project -> project.getId().getValue()).collect(Collectors.toSet());
        for (String projectId : projectIds) {
            if (!found.contains(projectId)) {
                throw new ProjectExperienceNotFoundException(projectId);
            }
        }
    }

    private ResumeResult detailResult(Resume resume) {
        return toResults(List.of(resume)).get(0);
    }

    private List<ResumeResult> toResults(List<Resume> resumes) {
        if (resumes.isEmpty()) {
            return List.of();
        }
        List<String> resumeIds = resumes.stream().map(resume -> resume.getId().getValue()).toList();
        Map<String, List<String>> skillIdIndex = resumeRepository.skillIdsByResumeIds(resumeIds);
        Map<String, List<String>> projectIdIndex = resumeRepository.projectIdsByResumeIds(resumeIds);
        List<String> allSkillIds = skillIdIndex.values().stream().flatMap(List::stream).distinct().toList();
        List<String> allProjectIds = projectIdIndex.values().stream().flatMap(List::stream).distinct().toList();
        Map<String, Skill> skillIndex = toSkillIndex(allSkillIds);
        Map<String, List<String>> knowledgeIndex = skillRepository.knowledgeIdsBySkillIds(allSkillIds);
        Map<String, ProjectExperience> projectIndex = toProjectIndex(allProjectIds);
        Map<String, String> templateIndex = toTemplateNameIndex(resumes);
        return resumes.stream()
                .map(resume -> toResult(resume,
                        skillIdIndex.getOrDefault(resume.getId().getValue(), List.of()),
                        projectIdIndex.getOrDefault(resume.getId().getValue(), List.of()),
                        skillIndex, knowledgeIndex, projectIndex, templateIndex))
                .toList();
    }

    private ResumeResult toResult(Resume resume, List<String> skillIds, List<String> projectIds,
            Map<String, Skill> skillIndex, Map<String, List<String>> knowledgeIndex,
            Map<String, ProjectExperience> projectIndex, Map<String, String> templateIndex) {
        List<SkillResult> skills = skillIds.stream().map(skillIndex::get).filter(Objects::nonNull)
                .map(skill -> ResultMapper.toSkillResult(skill,
                        knowledgeIndex.getOrDefault(skill.getId().getValue(), List.of())))
                .toList();
        List<ProjectResult> projects = projectIds.stream().map(projectIndex::get).filter(Objects::nonNull)
                .map(ResultMapper::toProjectResult).toList();
        String templateName = resume.getTemplateId() == null
                ? null
                : templateIndex.get(resume.getTemplateId());
        return new ResumeResult(resume.getId().getValue(), resume.getName(), resume.getTargetPosition(),
                resume.getStatus().name(), resume.getTemplateId(), templateName, resume.getProfileJson(), skills,
                projects, resume.getCreatedAt());
    }

    private Map<String, Skill> toSkillIndex(List<String> skillIds) {
        if (skillIds.isEmpty()) {
            return Map.of();
        }
        return skillRepository.findByIds(skillIds.stream().map(SkillId::new).toList()).stream()
                .collect(Collectors.toMap(skill -> skill.getId().getValue(), Function.identity()));
    }

    private Map<String, ProjectExperience> toProjectIndex(List<String> projectIds) {
        if (projectIds.isEmpty()) {
            return Map.of();
        }
        return projectRepository.findByIds(projectIds.stream().map(ProjectExperienceId::new).toList()).stream()
                .collect(Collectors.toMap(project -> project.getId().getValue(), Function.identity()));
    }

    private Map<String, String> toTemplateNameIndex(List<Resume> resumes) {
        List<String> templateIds = resumes.stream().map(Resume::getTemplateId).filter(Objects::nonNull).distinct()
                .toList();
        if (templateIds.isEmpty()) {
            return Map.of();
        }
        List<ResumeTemplateId> ids = templateIds.stream().map(ResumeTemplateId::new).toList();
        return templateRepository.findByIds(ids).stream().collect(Collectors.toMap(
                template -> template.getId().getValue(), ResumeTemplate::getName, (first, second) -> first));
    }

}
