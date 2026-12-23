package com.drizzlepal.domains.resume.application.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.drizzlepal.commons.utils.ProcessUtils;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.resume.application.dto.CreateResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ProjectAppDto;
import com.drizzlepal.domains.resume.application.assembler.ResultMapperAppAssembler;
import com.drizzlepal.domains.resume.application.dto.ResumeAppDto;
import com.drizzlepal.domains.resume.application.dto.ResumeAttachmentAppDto;
import com.drizzlepal.domains.resume.application.dto.SkillAppDto;
import com.drizzlepal.domains.resume.application.dto.UpdateResumeAppDto;
import com.drizzlepal.domains.resume.application.model.ResumeQueryAppModel;
import com.drizzlepal.domains.resume.domain.exception.ProjectExperienceNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.ResumeAttachmentNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.ResumeNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.exception.SkillNotFoundExceptionDomainException;
import com.drizzlepal.domains.resume.domain.model.aggregate.ProjectExperienceDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.ResumeTemplateDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.aggregate.SkillDomainAggregate;
import com.drizzlepal.domains.resume.domain.model.valueobject.ProjectExperienceIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeAttachmentDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.ResumeTemplateIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.valueobject.SkillIdDomainValueObj;
import com.drizzlepal.domains.resume.domain.model.enums.ResumeAttachmentKindDomainEnum;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;

/** 简历应用服务实现：主档 CRUD、分页与技能/项目关联替换，装配全程批量取数。 */
public class ResumeAppServiceImpl implements ResumeAppService {

    /** 简历仓储。 */
    private final ResumeRepositoryDomainRepository resumeRepository;

    /** 技能仓储。 */
    private final SkillRepositoryDomainRepository skillRepository;

    /** 项目经历仓储。 */
    private final ProjectExperienceRepositoryDomainRepository projectRepository;

    /** 模板仓储。 */
    private final ResumeTemplateRepositoryDomainRepository templateRepository;

    /** 附件仓储。 */
    private final ResumeAttachmentRepositoryDomainRepository attachmentRepository;

    /** 对象存储端口。 */
    private final ObjectStoragePortDomainPort objectStoragePort;

    /** 领域日志。 */
    private final DomainLogger domainLogger;

    /**
     * 构造简历应用服务。
     *
     * @param resumeRepository      简历仓储
     * @param skillRepository       技能仓储
     * @param projectRepository     项目经历仓储
     * @param templateRepository    模板仓储
     * @param attachmentRepository  附件仓储
     * @param objectStoragePort     对象存储端口
     * @param domainLogger          领域日志
     */
    public ResumeAppServiceImpl(ResumeRepositoryDomainRepository resumeRepository,
            SkillRepositoryDomainRepository skillRepository,
            ProjectExperienceRepositoryDomainRepository projectRepository,
            ResumeTemplateRepositoryDomainRepository templateRepository,
            ResumeAttachmentRepositoryDomainRepository attachmentRepository,
            ObjectStoragePortDomainPort objectStoragePort, DomainLogger domainLogger) {
        this.resumeRepository = resumeRepository;
        this.skillRepository = skillRepository;
        this.projectRepository = projectRepository;
        this.templateRepository = templateRepository;
        this.attachmentRepository = attachmentRepository;
        this.objectStoragePort = objectStoragePort;
        this.domainLogger = domainLogger;
    }

    @Override
    public ResumeAppDto create(CreateResumeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = new ResumeDomainAggregate(
                new ResumeIdDomainValueObj(UUID.randomUUID().toString()), ownerId, command.getName(),
                command.getTargetPosition(), null, command.getTemplateId(), command.getProfile(), List.of(), List.of());
        resume = resumeRepository.save(resume);
        domainLogger.trace(start, "创建简历",
                Map.of("resumeId", resume.getId().getValue(), "ownerId", ownerId, "name", resume.getName()));
        return detailResult(resume);
    }

    @Override
    public ResumeAppDto update(UpdateResumeAppDto command, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(command.getId(), ownerId);
        resume.updateInfo(command.getName(), command.getTargetPosition(), command.getTemplateId(),
                command.getProfile());
        if (command.getStatus() != null) {
            resume.setStatus(command.getStatus());
        }
        resume = resumeRepository.save(resume);
        domainLogger.trace(start, "更新简历",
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
        domainLogger.trace(start, "删除简历", Map.of("resumeId", resume.getId().getValue(), "ownerId", ownerId));
    }

    @Override
    public void replaceSkills(String resumeId, List<String> skillIds, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);
        resume.replaceSkills(skillIds);
        List<String> normalized = resume.getSkillIds();
        requireSkillsExist(normalized);
        resumeRepository.replaceSkills(resumeId, normalized);
        domainLogger.trace(start, "替换简历技能", Map.of("resumeId", resumeId, "skillCount", normalized.size()));
    }

    @Override
    public void replaceProjects(String resumeId, List<String> projectIds, String ownerId) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);
        resume.replaceProjects(projectIds);
        List<String> normalized = resume.getProjectIds();
        requireProjectsExist(normalized);
        resumeRepository.replaceProjects(resumeId, normalized);
        domainLogger.trace(start, "替换简历项目经历", Map.of("resumeId", resumeId, "projectCount", normalized.size()));
    }

    private ResumeDomainAggregate requireOwnedResume(String id, String ownerId) {
        ResumeDomainAggregate resume = resumeRepository.findById(new ResumeIdDomainValueObj(id))
                .orElseThrow(() -> new ResumeNotFoundExceptionDomainException(id));
        resume.assertOwnedBy(ownerId);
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

    @Override
    public ResumeAttachmentAppDto uploadAttachment(String resumeId, String ownerId, String fileName, String contentType,
            long size, InputStream inputStream) {
        long start = System.currentTimeMillis();
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);

        // 确定附件类型
        ResumeAttachmentKindDomainEnum kind = resolveKind(contentType);

        // 生成对象键
        String objectKey = objectKey(resumeId, fileName);

        // 读取文件字节
        byte[] fileBytes;
        try {
            fileBytes = inputStream.readAllBytes();
        } catch (IOException e) {
            throw new RuntimeException("读取附件内容失败", e);
        }

        // 上传原文件到对象存储
        objectStoragePort.putObject(objectKey, new ByteArrayInputStream(fileBytes), size, contentType);

        // 创建源附件记录
        String sourceAttachmentId = UUID.randomUUID().toString();
        ResumeAttachmentDomainValueObj sourceAttachment = new ResumeAttachmentDomainValueObj(
                sourceAttachmentId, resumeId, objectKey, fileName, contentType, size,
                kind, null, LocalDateTime.now(), false, null, null);
        sourceAttachment = attachmentRepository.save(sourceAttachment);

        // 如果是 Word 文档，异步转 PDF 并保存 PDF 附件
        String pdfAttachmentId = null;
        if (kind == ResumeAttachmentKindDomainEnum.DOCUMENT) {
            pdfAttachmentId = convertToPdfAndSave(resumeId, fileName, fileBytes, contentType);
            if (pdfAttachmentId != null) {
                sourceAttachment = new ResumeAttachmentDomainValueObj(
                        sourceAttachment.getId(), sourceAttachment.getResumeId(),
                        sourceAttachment.getObjectKey(), sourceAttachment.getFileName(),
                        sourceAttachment.getMimeType(), sourceAttachment.getSizeBytes(),
                        sourceAttachment.getKind(), pdfAttachmentId,
                        sourceAttachment.getCreatedAt(), sourceAttachment.getArchived(),
                        sourceAttachment.getArchivedAt(), sourceAttachment.getPurgeAt());
                attachmentRepository.save(sourceAttachment);
            }
        }

        domainLogger.trace(start, "上传简历附件",
                Map.of("resumeId", resumeId, "attachmentId", sourceAttachment.getId(), "fileName", fileName, "size", size));

        return toAttachmentResult(sourceAttachment);
    }

    @Override
    public List<ResumeAttachmentAppDto> listAttachments(String resumeId, String ownerId) {
        requireOwnedResume(resumeId, ownerId);
        return attachmentRepository.findByResumeId(resumeId).stream()
                .map(this::toAttachmentResult)
                .toList();
    }

    @Override
    public String getAttachmentUrl(String resumeId, String attachmentId, String ownerId) {
        ResumeDomainAggregate resume = requireOwnedResume(resumeId, ownerId);
        requireAttachment(resumeId, attachmentId);
        return objectStoragePort.buildAttachmentProxyUrl(resumeId, attachmentId);
    }

    @Override
    public void deleteAttachment(String resumeId, String attachmentId, String ownerId) {
        long start = System.currentTimeMillis();
        requireOwnedResume(resumeId, ownerId);
        ResumeAttachmentDomainValueObj attachment = requireAttachment(resumeId, attachmentId);
        attachmentRepository.deleteById(attachmentId);
        domainLogger.trace(start, "删除简历附件",
                Map.of("resumeId", resumeId, "attachmentId", attachmentId));
    }

    private ResumeAttachmentKindDomainEnum resolveKind(String contentType) {
        if (contentType == null) {
            return ResumeAttachmentKindDomainEnum.OTHER;
        }
        if (contentType.equals("application/pdf")) {
            return ResumeAttachmentKindDomainEnum.DOCUMENT;
        }
        if (contentType.equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) {
            return ResumeAttachmentKindDomainEnum.DOCUMENT;
        }
        if (contentType.startsWith("image/")) {
            return ResumeAttachmentKindDomainEnum.IMAGE;
        }
        if (contentType.startsWith("video/")) {
            return ResumeAttachmentKindDomainEnum.VIDEO;
        }
        if (contentType.startsWith("audio/")) {
            return ResumeAttachmentKindDomainEnum.AUDIO;
        }
        return ResumeAttachmentKindDomainEnum.OTHER;
    }

    private String objectKey(String resumeId, String fileName) {
        String ext = "";
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            ext = fileName.substring(dot);
        }
        return "resume/" + resumeId + "/" + UUID.randomUUID() + ext;
    }

    private ResumeAttachmentDomainValueObj requireAttachment(String resumeId, String attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .filter(att -> att.getResumeId().equals(resumeId))
                .orElseThrow(() -> new ResumeAttachmentNotFoundExceptionDomainException(attachmentId));
    }

    private String convertToPdfAndSave(String resumeId, String originalFileName, byte[] fileBytes,
            String originalContentType) {
        try {
            // 使用 LibreOffice headless 转换
            byte[] pdfBytes = ProcessUtils.convertToPdf(fileBytes, originalFileName);

            String pdfFileName = originalFileName.replaceFirst("\\.[^.]+$", "") + ".pdf";
            String pdfObjectKey = objectKey(resumeId, pdfFileName);
            objectStoragePort.putObject(pdfObjectKey,
                    new ByteArrayInputStream(pdfBytes), pdfBytes.length, "application/pdf");

            String pdfAttachmentId = UUID.randomUUID().toString();
            ResumeAttachmentDomainValueObj pdfAttachment = new ResumeAttachmentDomainValueObj(
                    pdfAttachmentId, resumeId, pdfObjectKey, pdfFileName, "application/pdf",
                    pdfBytes.length, ResumeAttachmentKindDomainEnum.DOCUMENT, null,
                    LocalDateTime.now(), false, null, null);
            attachmentRepository.save(pdfAttachment);

            return pdfAttachmentId;
        } catch (Exception e) {
            domainLogger.warn("Word 转 PDF 失败 resumeId={} error={}", resumeId, e.getMessage());
            return null;
        }
    }

    private ResumeAttachmentAppDto toAttachmentResult(ResumeAttachmentDomainValueObj attachment) {
        return new ResumeAttachmentAppDto(
                attachment.getId(),
                attachment.getResumeId(),
                attachment.getFileName(),
                attachment.getMimeType(),
                attachment.getSizeBytes(),
                attachment.getKind().getCode(),
                attachment.getPdfAttachmentId(),
                attachment.getCreatedAt(),
                attachment.getArchived(),
                attachment.getArchivedAt());
    }

}

