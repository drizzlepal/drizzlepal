package com.drizzlepal.domains.auth.infrastructure;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

/**
 * @SpringBootTest 集成测试的配置，启用全部自动配置（排除 Dubbo）， 通过 @ComponentScan 发现
 *                 infrastructure 下所有 bean（controller、persistence 等）。
 */
@SpringBootConfiguration
@ComponentScan(basePackages = "com.drizzlepal.domains.auth.infrastructure", excludeFilters = {
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = com.drizzlepal.domains.auth.infrastructure.port.MinioAvatarStorageInfraPort.class),
        @Filter(type = FilterType.ASSIGNABLE_TYPE,
                classes = com.drizzlepal.domains.auth.infrastructure.controller.TestWebMvcApplication.class),
        @Filter(type = FilterType.REGEX,
                pattern = "com\\.drizzlepal\\.domains\\.auth\\.infrastructure\\.config\\.SpringDocLogPrintTest.*") })
@EnableAutoConfiguration
public class TestAuthInfrastructureApplication {

    /**
     * 头像存储假实现：测试上下文不依赖 MinIO 容器，仅记录调用并返回确定 URL。
     */
    @org.springframework.context.annotation.Bean
    @org.springframework.context.annotation.Primary
    public com.drizzlepal.domains.auth.domain.port.AvatarStorageDomainPort avatarStorageDomainPort() {
        return (userId, fileName, contentType, content, size) -> "http://avatar.test/" + userId + "/avatar.png";
    }

    /**
     * 内置实体删除守卫的放行实现：实现类位于 common 域基础设施层，本测试上下文只扫描 auth
     * 域基础设施包，提供空实现避免依赖缺失，删除权限的真实校验由专门测试覆盖。
     */
    @org.springframework.context.annotation.Bean
    public com.drizzlepal.domains.common.application.port.BuiltInEntityDeleteGuardAppPort builtInEntityDeleteGuardAppPort() {
        return () -> {
        };
    }

}
