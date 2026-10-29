package com.drizzlepal.domains.tag.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.domains.tag.application.port.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.port.TagApplicationCachePort;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;
import com.drizzlepal.domains.tag.application.service.CachingTagAdminService;
import com.drizzlepal.domains.tag.application.service.CachingTagCategoryAdminService;
import com.drizzlepal.domains.tag.application.service.TagAdminService;
import com.drizzlepal.domains.tag.application.service.TagAdminServiceImpl;
import com.drizzlepal.domains.tag.application.service.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAdminServiceImpl;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainService;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
public class TagApplicationConfig implements InfrastructureConfig {

    @Bean
    public TagCategoryDomainService tagCategoryDomainService(TagCategoryRepository tagCategoryRepository) {
        return new TagCategoryDomainService(tagCategoryRepository);
    }

    /**
     * 标签类别管理服务（缓存装饰器）：类别树与类别+标签树读路径走缓存。
     *
     * @param tagCategoryRepository    标签类别仓储
     * @param tagRepository            标签仓储
     * @param tagCategoryDomainService 标签类别领域服务
     * @param tagCategoryQuery         标签类别查询
     * @param domainLogger             领域日志
     * @param tagAuthorizationPort     标签授权端口
     * @param cacheManager             缓存管理器
     * @return 标签类别管理服务
     */
    @Bean
    public TagCategoryAdminService tagCategoryAdminService(TagCategoryRepository tagCategoryRepository,
            TagRepository tagRepository, TagCategoryDomainService tagCategoryDomainService, DomainLogger domainLogger,
            TagAuthorizationPort tagAuthorizationPort, TagCachePort tagCachePort,
            TagApplicationCachePort tagApplicationCachePort) {
        return new CachingTagCategoryAdminService(new TagCategoryAdminServiceImpl(tagCategoryRepository, tagRepository,
                tagCategoryDomainService, tagCachePort, domainLogger, tagAuthorizationPort), tagApplicationCachePort);
    }

    @Bean
    public TagAdminService tagAdminService(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            DomainLogger domainLogger, TagAuthorizationPort tagAuthorizationPort, TagReferencePort tagReferencePort,
            TagApplicationCachePort tagApplicationCachePort, TagCachePort tagCachePort) {
        return new CachingTagAdminService(new TagAdminServiceImpl(tagRepository, tagCategoryRepository, tagCachePort,
                domainLogger, tagAuthorizationPort, tagReferencePort), tagApplicationCachePort);
    }

}
