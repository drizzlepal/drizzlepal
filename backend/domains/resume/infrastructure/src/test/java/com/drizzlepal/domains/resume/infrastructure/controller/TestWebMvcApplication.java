package com.drizzlepal.domains.resume.infrastructure.controller;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.resume.application.service.KnowledgeAppService;
import com.drizzlepal.domains.resume.application.service.ResumeAppService;
import com.drizzlepal.domains.resume.application.service.SkillAppService;
import com.drizzlepal.domains.resume.application.service.TemplateAppService;
import com.drizzlepal.domains.resume.application.service.ProjectAppService;

/** @WebMvcTest Web 层切片测试配置：扫描控制器包并提供 mock 应用服务 Bean。 */
@SpringBootConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.resume.infrastructure.controller" })
@EnableAutoConfiguration
public class TestWebMvcApplication {

    /** 手动 @ComponentScan 不会注册 TypeExcludeFilter，所有控制器都会进上下文，需提供全部依赖 mock。 */
    @Bean
    public ResumeAppService resumeAppService() {
        return org.mockito.Mockito.mock(ResumeAppService.class);
    }

    @Bean
    public ProjectAppService projectAppService() {
        return org.mockito.Mockito.mock(ProjectAppService.class);
    }

    @Bean
    public TemplateAppService templateAppService() {
        return org.mockito.Mockito.mock(TemplateAppService.class);
    }

    @Bean
    public SkillAppService skillAppService() {
        return org.mockito.Mockito.mock(SkillAppService.class);
    }

    @Bean
    public KnowledgeAppService knowledgeAppService() {
        return org.mockito.Mockito.mock(KnowledgeAppService.class);
    }

    @Bean
    public TokenContextProvider tokenContextProvider() {
        return org.mockito.Mockito.mock(TokenContextProvider.class);
    }

}
