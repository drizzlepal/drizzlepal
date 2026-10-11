package com.drizzlepal.domains.tag.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.drizzlepal.commons.cache.api.CacheManager;
import com.drizzlepal.domains.tag.application.admin.TagAdminService;
import com.drizzlepal.domains.tag.application.admin.TagAdminServiceImpl;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminService;
import com.drizzlepal.domains.tag.application.admin.TagCategoryAdminServiceImpl;
import com.drizzlepal.domains.tag.application.authorization.TagAuthorizationPort;
import com.drizzlepal.domains.tag.application.port.TagReferencePort;
import com.drizzlepal.domains.tag.application.query.TagCategoryQuery;
import com.drizzlepal.domains.tag.application.query.TagQuery;
import com.drizzlepal.domains.tag.domain.port.TagCachePort;
import com.drizzlepal.domains.tag.domain.repository.TagCategoryRepository;
import com.drizzlepal.domains.tag.domain.repository.TagRepository;
import com.drizzlepal.domains.tag.domain.service.TagCategoryDomainService;
import com.drizzlepal.domains.tag.infrastructure.cache.CachingTagAdminService;
import com.drizzlepal.domains.tag.infrastructure.cache.CachingTagCategoryAdminService;
import com.drizzlepal.domains.tag.infrastructure.cache.TagCachePortImpl;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;

@Configuration
public class TagApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public TagCategoryDomainService tagCategoryDomainService(TagCategoryRepository tagCategoryRepository) {
        return new TagCategoryDomainService(tagCategoryRepository);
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
    public TagCategoryAdminService tagCategoryAdminService(TagCategoryRepository tagCategoryRepository,
            TagRepository tagRepository, TagCategoryDomainService tagCategoryDomainService,
            TagCategoryQuery tagCategoryQuery, DomainLogger domainLogger, TagAuthorizationPort tagAuthorizationPort,
            TagCachePort tagCachePort, CacheManager cacheManager) {
        return new CachingTagCategoryAdminService(
                new TagCategoryAdminServiceImpl(tagCategoryRepository, tagRepository, tagCategoryDomainService,
                        tagCategoryQuery, tagCachePort, domainLogger, tagAuthorizationPort),
                cacheManager);
    }

    /**
     * 标签缓存失效端口。
     *
     * @param cacheManager
     *        缓存管理器
     * @return 标签缓存失效端口
     */
    @Bean
    public TagCachePort tagCachePort(CacheManager cacheManager) {
        return new TagCachePortImpl(cacheManager);
    }

    /**
     * 标签管理服务（缓存装饰器）：单标签与批量查询读路径走缓存。
     *
     * @param tagRepository
     *        标签仓储
     * @param tagCategoryRepository
     *        标签类别仓储
     * @param tagQuery
     *        标签查询
     * @param tagCachePort
     *        标签缓存失效端口
     * @param domainLogger
     *        领域日志
     * @param tagAuthorizationPort
     *        标签授权端口
     * @param tagReferencePort
     *        标签跨域引用端口
     * @param cacheManager
     *        缓存管理器
     * @return 标签管理服务
     */
    @Bean
    public TagAdminService tagAdminService(TagRepository tagRepository, TagCategoryRepository tagCategoryRepository,
            TagQuery tagQuery, TagCachePort tagCachePort, DomainLogger domainLogger,
            TagAuthorizationPort tagAuthorizationPort, TagReferencePort tagReferencePort,
            CacheManager cacheManager) {
        return new CachingTagAdminService(
                new TagAdminServiceImpl(tagRepository, tagCategoryRepository, tagQuery, tagCachePort, domainLogger,
                        tagAuthorizationPort, tagReferencePort),
                cacheManager);
    }

}
