package com.drizzlepal.domains.tag.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagAdminServiceImpl;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminServiceImpl;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;

@Configuration
public class TagApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public TagCategoryDomainService tagCategoryDomainService(TagCategoryRepository tagCategoryRepository) {
        return new TagCategoryDomainService(tagCategoryRepository);
    }

    @Bean
    public TagCategoryAdminService tagCategoryAdminService(TagCategoryRepository tagCategoryRepository,
            TagRepository tagRepository, TagCategoryDomainService tagCategoryDomainService,
            TagCategoryQuery tagCategoryQuery, DomainLogger domainLogger, TagAuthorizationPort tagAuthorizationPort) {
        return new TagCategoryAdminServiceImpl(tagCategoryRepository, tagRepository, tagCategoryDomainService,
                tagCategoryQuery, domainLogger, tagAuthorizationPort);
    }

    @Bean
    public TagAdminService tagAdminService(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            TagQuery tagQuery, DomainLogger domainLogger, TagAuthorizationPort tagAuthorizationPort) {
        return new TagAdminServiceImpl(tagRepository, tagCategoryRepository, tagQuery, domainLogger,
                tagAuthorizationPort);
    }

}
