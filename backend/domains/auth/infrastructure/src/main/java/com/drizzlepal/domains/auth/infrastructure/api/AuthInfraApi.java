package com.drizzlepal.domains.auth.infrastructure.api;

import com.drizzlepal.commons.logging.annotation.TraceLog;
import com.drizzlepal.commons.security.annotation.RequirePermission;
import com.drizzlepal.domains.auth.api.AuthRpcApi;
import com.drizzlepal.domains.auth.api.command.GetAuthenticationInfoRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.GetUsersByIdsRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.AuthenticationInfoRpcApiResult;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.auth.api.result.UserBriefRpcApiResult;
import com.drizzlepal.domains.auth.application.service.AuthAppService;
import com.drizzlepal.domains.auth.application.service.AuthorizationAppService;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.ResourceAccessAppDto;
import com.drizzlepal.domains.auth.domain.model.valueobject.DataAccessScopeDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

@Component
@DubboService
public class AuthInfraApi implements AuthRpcApi, InfrastructureApi {

    /**
     * 认证应用服务，用于登录凭证校验与身份信息查询
     */
    private final AuthAppService authApplicationService;

    /**
     * 用户领域仓库，用于按 ID 批量查询用户聚合
     */
    private final UserRepositoryDomainRepository userRepository;

    /**
     * 授权应用服务，用于资源访问权限的校验与解析
     */
    private final AuthorizationAppService authorizationService;

    /**
     * 构造 auth 基础设施 API 实现。
     *
     * @param authApplicationService 认证应用服务
     * @param authorizationService   授权应用服务
     * @param userRepository         用户领域仓库
     */
    public AuthInfraApi(AuthAppService authApplicationService, AuthorizationAppService authorizationService,
            UserRepositoryDomainRepository userRepository) {
        this.authApplicationService = authApplicationService;
        this.authorizationService = authorizationService;
        this.userRepository = userRepository;
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.auth.info")
    public AuthenticationInfoRpcApiResult getAuthenticationInfo(GetAuthenticationInfoRpcApiCommand command) {
        AuthenticationInfoAppDto result = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoAppDto(command.getAccessToken()));
        return new AuthenticationInfoRpcApiResult(result.getUserId(), result.getUsername(), result.getSessionId(),
                result.getRoleIds(), result.getPermissionIds(), result.getResourceIds());
    }

    @Override
    @TraceLog
    @RequirePermission("api.admin.auth.authorize")
    public ResourceAccessRpcApiResult resolveResourceAccess(ResolveResourceAccessRpcApiCommand command) {
        ResourceAccessAppDto result = authorizationService.resolveResourceAccess(command.getUserId(),
                command.getResourceId());
        if (!result.isGranted() || result.getDataScope() == null) {
            return new ResourceAccessRpcApiResult(result.isGranted(), false, false, List.of(), List.of(), List.of(),
                    List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        }
        DataAccessScopeDomainValueObj scope = result.getDataScope();
        return new ResourceAccessRpcApiResult(true, true, scope.isSelfOnly(), List.copyOf(scope.getCategoryWhitelist()),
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
    @TraceLog
    @RequirePermission("api.admin.users.detail")
    public List<UserBriefRpcApiResult> getUserBriefs(GetUsersByIdsRpcApiCommand command) {
        List<String> userIds = command.getUserIds() == null ? List.of() : command.getUserIds();
        return userRepository.findByIds(userIds).stream()
                .map(user -> new UserBriefRpcApiResult(user.getId().getValue(), user.getUsername())).toList();
    }

}
