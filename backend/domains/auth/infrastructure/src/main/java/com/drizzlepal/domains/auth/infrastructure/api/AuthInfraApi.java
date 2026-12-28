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
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.domain.model.valueobject.ResourceIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.model.valueobject.UserIdDomainValueObj;
import com.drizzlepal.domains.auth.domain.repository.AuthQueryRepositoryDomainRepository;
import com.drizzlepal.domains.auth.domain.repository.UserRepositoryDomainRepository;
import com.drizzlepal.domains.common.infrastructure.api.InfrastructureApi;

import java.util.List;
import java.util.Set;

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
     * 权限查询仓库，用于按用户 ID 查找资源 ID 集合
     */
    private final AuthQueryRepositoryDomainRepository authQueryRepository;

    /**
     * 构造 auth 基础设施 API 实现。
     *
     * @param authApplicationService 认证应用服务
     * @param userRepository         用户领域仓库
     * @param authQueryRepository    权限查询仓库
     */
    public AuthInfraApi(AuthAppService authApplicationService,
            UserRepositoryDomainRepository userRepository,
            AuthQueryRepositoryDomainRepository authQueryRepository) {
        this.authApplicationService = authApplicationService;
        this.userRepository = userRepository;
        this.authQueryRepository = authQueryRepository;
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
    public ResourceAccessRpcApiResult resolveResourceAccess(ResolveResourceAccessRpcApiCommand command) {
        UserIdDomainValueObj userId = new UserIdDomainValueObj(command.getUserId());
        Set<ResourceIdDomainValueObj> userResourceIds = authQueryRepository.findResourceIdsByUserId(userId);
        boolean isGranted = userResourceIds.stream()
                .anyMatch(rid -> rid.getValue().equals(command.getResourceId()));
        return new ResourceAccessRpcApiResult(isGranted, false, false, List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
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
