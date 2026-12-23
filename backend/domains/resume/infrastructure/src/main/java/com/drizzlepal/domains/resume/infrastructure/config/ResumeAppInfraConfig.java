package com.drizzlepal.domains.resume.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.commons.security.TokenCodec;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppServiceImpl;
import com.drizzlepal.domains.resume.application.service.ProjectAppService;
import com.drizzlepal.domains.resume.application.service.ProjectAppServiceImpl;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.application.service.ResumeAppServiceImpl;
import com.drizzlepal.domains.resume.application.service.SkillAppService;
import com.drizzlepal.domains.resume.application.service.SkillAppServiceImpl;
import com.drizzlepal.domains.resume.application.service.TemplateAppService;
import com.drizzlepal.domains.resume.application.service.TemplateAppServiceImpl;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepositoryDomainRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeAttachmentRepositoryDomainRepository;
import com.drizzlepal.domains.resume.infrastructure.assembler.ResumeAttachmentInfraAssembler;
import com.drizzlepal.domains.resume.infrastructure.persistence.mapper.ResumeAttachmentInfraMapper;
import com.drizzlepal.domains.resume.infrastructure.persistence.repository.ResumeAttachmentInfraRepository;
import com.drizzlepal.domains.common.domain.port.ObjectStoragePortDomainPort;

/** 简历应用装配配置：以 {@code @Bean} 手动构造各应用服务（不用 {@code @Service}）。 */
@Configuration
public class ResumeAppInfraConfig implements InfrastructureConfig {

    @Bean
    public ResumeAttachmentInfraAssembler resumeAttachmentInfraAssembler() {
        return new ResumeAttachmentInfraAssembler();
    }

    @Bean
    public ResumeAttachmentInfraRepository resumeAttachmentInfraRepository(
            ResumeAttachmentInfraMapper attachmentMapper,
            ResumeAttachmentInfraAssembler assembler) {
        return new ResumeAttachmentInfraRepository(attachmentMapper, assembler);
    }

    @Bean
    public ResumeAppService resumeService(ResumeRepositoryDomainRepository resumeRepository,
            SkillRepositoryDomainRepository skillRepository,
            ProjectExperienceRepositoryDomainRepository projectRepository,
            ResumeTemplateRepositoryDomainRepository templateRepository,
            ResumeAttachmentRepositoryDomainRepository attachmentRepository,
            ObjectStoragePortDomainPort objectStoragePort, DomainLogger domainLogger) {
        return new ResumeAppServiceImpl(resumeRepository, skillRepository, projectRepository, templateRepository,
                attachmentRepository, objectStoragePort, domainLogger);
    }

    @Bean
    public SkillAppService skillService(SkillRepositoryDomainRepository skillRepository,
            KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository, DomainLogger domainLogger) {
        return new SkillAppServiceImpl(skillRepository, knowledgeEntryRepository, domainLogger);
    }

    @Bean
    public KnowledgeAppService knowledgeService(KnowledgeEntryRepositoryDomainRepository knowledgeEntryRepository,
            SkillRepositoryDomainRepository skillRepository, DomainLogger domainLogger) {
        return new KnowledgeAppServiceImpl(knowledgeEntryRepository, skillRepository, domainLogger);
    }

    @Bean
    public ProjectAppService projectService(ProjectExperienceRepositoryDomainRepository projectRepository,
            DomainLogger domainLogger) {
        return new ProjectAppServiceImpl(projectRepository, domainLogger);
    }

    @Bean
    public TemplateAppService templateService(ResumeTemplateRepositoryDomainRepository templateRepository,
            DomainLogger domainLogger) {
        return new TemplateAppServiceImpl(templateRepository, domainLogger);
    }

}