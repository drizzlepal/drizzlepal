package com.drizzlepal.domains.risk.infrastructure;

import java.util.List;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;

import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.GetAuthenticationInfoRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.GetUsersByIdsRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.AuthenticationInfoRpcApiResult;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.auth.api.result.UserBriefRpcApiResult;

/**
 * @SpringBootTest 集成测试配置：启动全部自动配置（MyBatis-Plus / Liquibase / Web / 安全），
 *                 通过 @ComponentScan 发现 risk infrastructure 下所有 bean。 跨域授权走固定放行的
 *                 AuthRpcApi 桩（避免依赖 Dubbo）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(basePackages = { "com.drizzlepal.domains.risk.infrastructure",
        "com.drizzlepal.domains.risk.application" }, excludeFilters = {
                @Filter(type = FilterType.REGEX, pattern = ".*controller\\.TestWebMvcApplication.*") })
public class TestRiskInfrastructureApplication {

    /**
     * 测试专用 AuthRpcApi 桩：资源访问一律放行（数据权限无策略、非 selfOnly）。
     *
     * @return 授权门面桩
     */
    @Bean
    public AuthRpcApi authApiServiceStub() {
        return new AuthRpcApi() {

            @Override
            public ResourceAccessRpcApiResult resolveResourceAccess(ResolveResourceAccessRpcApiCommand command) {
                List<String> empty = List.of();
                return new ResourceAccessRpcApiResult(true, false, false, empty, empty, empty, empty, empty, empty, empty,
                        empty, empty, empty);
            }

            @Override
            public AuthenticationInfoRpcApiResult getAuthenticationInfo(GetAuthenticationInfoRpcApiCommand command) {
                return null;
            }

            @Override
            public List<UserBriefRpcApiResult> getUserBriefs(GetUsersByIdsRpcApiCommand command) {
                return List.of();
            }
        };
    }

}
