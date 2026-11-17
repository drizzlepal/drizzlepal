package com.drizzlepal.domains.tag.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.drizzlepal.domains.tag.application.port.TagAuthorizationAppPort;
import com.drizzlepal.domains.tag.application.port.TagCacheAppPort;
import com.drizzlepal.domains.tag.application.port.TagReferenceAppPort;
import com.drizzlepal.domains.tag.application.service.CachingTagAppService;
import com.drizzlepal.domains.tag.application.service.CachingTagCategoryAppService;
import com.drizzlepal.domains.tag.application.service.TagAppService;
import com.drizzlepal.domains.tag.application.service.TagAppServiceImpl;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppService;
import com.drizzlepal.domains.tag.application.service.TagCategoryAppServiceImpl;
import com.drizzlepal.domains.tag.application.service.TagCategoryDomainAppService;
import com.drizzlepal.domains.tag.domain.port.TagCachePortDomainPort;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepositoryDomainRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepositoryDomainRepository;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.InfrastructureConfig;

@Configuration
@EnableScheduling
public class TagAppInfraConfig implements InfrastructureConfig {

    @Bean
    public TagCategoryDomainAppService tagCategoryDomainService(
            TagCategoryRepositoryDomainRepository tagCategoryRepository) {
        return new TagCategoryDomainAppService(tagCategoryRepository);
    }

    /**
     * 标签类别管理服务（缓存装饰器）：类别树与类别+标签树读路径走缓存。
     *
     * @param tagCategoryRepository
     *        标签类别仓储
     * @param tagRepository
     *        标签仓储
     * @param tagCategoryDomainService
     *        标签类别领域服务
     * @param tagCategoryQuery
     *        标签类别查询
     * @param domainLogger
     *        领域日志
     * @param tagAuthorizationPort
     *        标签授权端口
     * @param cacheManager
     *        缓存管理器
     * @return 标签类别管理服务
     */
    @Bean
    public TagCategoryAppService tagCategoryAdminService(TagCategoryRepositoryDomainRepository tagCategoryRepository,
            TagRepositoryDomainRepository tagRepository, TagCategoryDomainAppService tagCategoryDomainService,
            DomainLogger domainLogger, TagAuthorizationAppPort tagAuthorizationPort,
            TagCachePortDomainPort tagCachePort, TagCacheAppPort tagApplicationCachePort) {
        return new CachingTagCategoryAppService(new TagCategoryAppServiceImpl(tagCategoryRepository, tagRepository,
                tagCategoryDomainService, tagCachePort, domainLogger, tagAuthorizationPort), tagApplicationCachePort);
    }

    @Bean
    public TagAppService tagAdminService(TagRepositoryDomainRepository tagRepository,
            TagCategoryRepositoryDomainRepository tagCategoryRepository, DomainLogger domainLogger,
            TagAuthorizationAppPort tagAuthorizationPort, TagReferenceAppPort tagReferencePort,
            TagCacheAppPort tagApplicationCachePort, TagCachePortDomainPort tagCachePort) {
        return new CachingTagAppService(new TagAppServiceImpl(tagRepository, tagCategoryRepository, tagCachePort,
                domainLogger, tagAuthorizationPort, tagReferencePort), tagApplicationCachePort);
    }

}
