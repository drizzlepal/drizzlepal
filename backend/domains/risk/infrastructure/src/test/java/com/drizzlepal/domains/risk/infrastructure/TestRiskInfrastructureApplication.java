package com.drizzlepal.domains.risk.infrastructure;

import java.util.List;

import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;

import com.drizzlepal.domains.auth.api.AuthApiService;
import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.command.ApiGetUsersByIdsCommand;
import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.result.ApiUserBriefResult;

/**
 * @SpringBootTest 集成测试配置：启动全部自动配置（MyBatis-Plus / Liquibase / Web / 安全），
 *                 通过 @ComponentScan 发现 risk infrastructure 下所有 bean。 跨域授权走固定放行的
 *                 AuthApiService 桩（避免依赖 Dubbo）。
 */
@SpringBootConfiguration
@EnableAutoConfiguration
@ComponentScan(
        basePackages = { "com.drizzlepal.domains.risk.infrastructure", "com.drizzlepal.domains.risk.application" })
public class TestRiskInfrastructureApplication {

    /**
     * 测试专用 AuthApiService 桩：资源访问一律放行（数据权限无策略、非 selfOnly）。
     *
     * @return 授权门面桩
     */
    @Bean
    public AuthApiService authApiServiceStub() {
        return new AuthApiService() {

            @Override
            public ApiResourceAccessResult resolveResourceAccess(ApiResolveResourceAccessCommand command) {
                List<String> empty = List.of();
                return new ApiResourceAccessResult(true, false, false, empty, empty, empty, empty, empty, empty, empty,
                        empty, empty, empty);
            }

            @Override
            public ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command) {
                return null;
            }

            @Override
            public List<ApiUserBriefResult> getUserBriefs(ApiGetUsersByIdsCommand command) {
                return List.of();
            }
        };
    }

}
