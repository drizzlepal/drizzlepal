package com.drizzlepal.domains.resume.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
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
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepository;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 简历应用装配配置：以 {@code @Bean} 手动构造各应用服务（不用 {@code @Service}）。 */
@Configuration
public class ResumeApplicationConfig implements InfrastructureConfig {

    @Bean
    public ResumeAppService resumeService(ResumeRepository resumeRepository, SkillRepository skillRepository,
            ProjectExperienceRepository projectRepository, ResumeTemplateRepository templateRepository,
            DomainLogger domainLogger) {
        return new ResumeAppServiceImpl(resumeRepository, skillRepository, projectRepository, templateRepository,
                domainLogger);
    }

    @Bean
    public SkillAppService skillService(SkillRepository skillRepository, KnowledgeEntryRepository knowledgeEntryRepository,
            DomainLogger domainLogger) {
        return new SkillAppServiceImpl(skillRepository, knowledgeEntryRepository, domainLogger);
    }

    @Bean
    public KnowledgeAppService knowledgeService(KnowledgeEntryRepository knowledgeEntryRepository,
            SkillRepository skillRepository, DomainLogger domainLogger) {
        return new KnowledgeAppServiceImpl(knowledgeEntryRepository, skillRepository, domainLogger);
    }

    @Bean
    public ProjectAppService projectService(ProjectExperienceRepository projectRepository, DomainLogger domainLogger) {
        return new ProjectAppServiceImpl(projectRepository, domainLogger);
    }

    @Bean
    public TemplateAppService templateService(ResumeTemplateRepository templateRepository, DomainLogger domainLogger) {
        return new TemplateAppServiceImpl(templateRepository, domainLogger);
    }

}
