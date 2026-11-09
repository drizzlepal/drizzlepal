package com.drizzlepal.domains.auth.api;

import java.util.List;

import com.drizzlepal.domains.common.api.RpcApi;

import com.drizzlepal.domains.auth.api.command.GetAuthenticationInfoRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.GetUsersByIdsRpcApiCommand;
import com.drizzlepal.domains.auth.api.command.ResolveResourceAccessRpcApiCommand;
import com.drizzlepal.domains.auth.api.result.AuthenticationInfoRpcApiResult;
import com.drizzlepal.domains.auth.api.result.ResourceAccessRpcApiResult;
import com.drizzlepal.domains.auth.api.result.UserBriefRpcApiResult;

public interface AuthRpcApi extends RpcApi {

    /**
     * 获取认证信息。
     *
     * @param command 查询命令
     * @return 认证信息结果
     */
    AuthenticationInfoRpcApiResult getAuthenticationInfo(GetAuthenticationInfoRpcApiCommand command);

    /**
     * 解析资源访问权限。
     *
     * @param command 查询命令
     * @return 资源访问结果
     */
    ResourceAccessRpcApiResult resolveResourceAccess(ResolveResourceAccessRpcApiCommand command);

    /**
     * 按 ID 批量获取用户简要信息。
     *
     * @param command
     *        查询命令
     * @return 用户简要信息列表（未命中的 ID 静默跳过）
     */
    List<UserBriefRpcApiResult> getUserBriefs(GetUsersByIdsRpcApiCommand command);

}
