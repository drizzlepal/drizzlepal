package com.drizzlepal.domains.resume.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;
import com.drizzlepal.domains.resume.application.service.KnowledgeService;
import com.drizzlepal.domains.resume.application.service.KnowledgeServiceImpl;
import com.drizzlepal.domains.resume.application.service.ProjectService;
import com.drizzlepal.domains.resume.application.service.ProjectServiceImpl;
import com.drizzlepal.domains.resume.application.service.ResumeService;
import com.drizzlepal.domains.resume.application.service.ResumeServiceImpl;
import com.drizzlepal.domains.resume.application.service.SkillService;
import com.drizzlepal.domains.resume.application.service.SkillServiceImpl;
import com.drizzlepal.domains.resume.application.service.TemplateService;
import com.drizzlepal.domains.resume.application.service.TemplateServiceImpl;
import com.drizzlepal.domains.resume.domain.repository.KnowledgeEntryRepository;
import com.drizzlepal.domains.resume.domain.repository.ProjectExperienceRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeRepository;
import com.drizzlepal.domains.resume.domain.repository.ResumeTemplateRepository;
import com.drizzlepal.domains.resume.domain.repository.SkillRepository;

/** 简历应用装配配置：以 {@code @Bean} 手动构造各应用服务（不用 {@code @Service}）。 */
@Configuration
public class ResumeApplicationConfig implements InfrastructureConfig {

    @Bean
    public ResumeService resumeService(ResumeRepository resumeRepository, SkillRepository skillRepository,
            ProjectExperienceRepository projectRepository, ResumeTemplateRepository templateRepository,
            DomainLogger domainLogger) {
        return new ResumeServiceImpl(resumeRepository, skillRepository, projectRepository, templateRepository,
                domainLogger);
    }

    @Bean
    public SkillService skillService(SkillRepository skillRepository, KnowledgeEntryRepository knowledgeEntryRepository,
            DomainLogger domainLogger) {
        return new SkillServiceImpl(skillRepository, knowledgeEntryRepository, domainLogger);
    }

    @Bean
    public KnowledgeService knowledgeService(KnowledgeEntryRepository knowledgeEntryRepository,
            SkillRepository skillRepository, DomainLogger domainLogger) {
        return new KnowledgeServiceImpl(knowledgeEntryRepository, skillRepository, domainLogger);
    }

    @Bean
    public ProjectService projectService(ProjectExperienceRepository projectRepository, DomainLogger domainLogger) {
        return new ProjectServiceImpl(projectRepository, domainLogger);
    }

    @Bean
    public TemplateService templateService(ResumeTemplateRepository templateRepository, DomainLogger domainLogger) {
        return new TemplateServiceImpl(templateRepository, domainLogger);
    }

}
