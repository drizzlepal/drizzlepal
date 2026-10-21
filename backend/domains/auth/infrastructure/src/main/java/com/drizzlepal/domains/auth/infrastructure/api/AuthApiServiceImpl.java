package com.drizzlepal.domains.auth.infrastructure.api;

import com.drizzlepal.domains.common.api.service.AbstractApiService;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.command.ApiGetUsersByIdsCommand;
import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.result.ApiUserBriefResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.auth.application.authorization.AuthorizationService;
import com.drizzlepal.domains.auth.application.authorization.DataAccessScope;
import com.drizzlepal.domains.auth.application.authorization.ResourceAccessResult;
import com.drizzlepal.domains.auth.application.query.UserQuery;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

@Component
@DubboService
public class AuthApiServiceImpl extends AbstractApiService implements AuthApiService {

    private final AuthApplicationService authApplicationService;

    private final AuthorizationService authorizationService;

    private final UserQuery userQuery;

    /**
     * 构造认证 API 门面实现。
     *
     * @param authApplicationService
     *        认证应用服务
     * @param authorizationService
     *        授权服务
     * @param userQuery
     *        用户查询
     */
    public AuthApiServiceImpl(AuthApplicationService authApplicationService, AuthorizationService authorizationService,
            UserQuery userQuery) {
        this.authApplicationService = authApplicationService;
        this.authorizationService = authorizationService;
        this.userQuery = userQuery;
    }

    @Override
    public ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command) {
        AuthenticationInfoResult result = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoCommand(command.getAccessToken()));
        return new ApiAuthenticationInfoResult(result.getUserId(), result.getUsername(), result.getSessionId(),
                result.getRoleIds(), result.getPermissionIds(), result.getResourceIds());
    }

    @Override
    public ApiResourceAccessResult resolveResourceAccess(ApiResolveResourceAccessCommand command) {
        ResourceAccessResult result = authorizationService.resolveResourceAccess(command.getUserId(),
                command.getResourceId());
        if (!result.isGranted() || result.getDataScope() == null) {
            return new ApiResourceAccessResult(result.isGranted(), false, false, List.of(), List.of(), List.of(),
                    List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        }
        DataAccessScope scope = result.getDataScope();
        return new ApiResourceAccessResult(true, true, scope.isSelfOnly(), List.copyOf(scope.getCategoryWhitelist()),
                List.copyOf(scope.getCategoryBlacklist()), List.copyOf(scope.getTagWhitelist()),
                List.copyOf(scope.getTagBlacklist()), List.copyOf(scope.getOrganizationWhitelist()),
                List.copyOf(scope.getOrganizationBlacklist()), List.copyOf(scope.getOwnerWhitelist()),
                List.copyOf(scope.getOwnerBlacklist()), List.copyOf(scope.getResourceTypeWhitelist()),
                List.copyOf(scope.getResourceTypeBlacklist()));
    }

    /**
     * 按 ID 批量获取用户简要信息（登录名等展示字段）。
     *
     * @param command
     *        查询命令
     * @return 用户简要信息列表（未命中的 ID 静默跳过）
     */
    @Override
    public List<ApiUserBriefResult> getUserBriefs(ApiGetUsersByIdsCommand command) {
        List<String> userIds = command.getUserIds() == null ? List.of() : command.getUserIds();
        return userQuery.findByIds(userIds).stream()
                .map(user -> new ApiUserBriefResult(user.getId().getValue(), user.getUsername()))
                .toList();
    }

}
