package com.drizzlepal.domains.auth.api.service;

import java.util.List;

import com.drizzlepal.domains.common.api.service.ApiService;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.command.ApiGetUsersByIdsCommand;
import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;
import com.drizzlepal.domains.auth.api.result.ApiUserBriefResult;

public interface AuthApiService extends ApiService {

    ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command);

    ApiResourceAccessResult resolveResourceAccess(ApiResolveResourceAccessCommand command);

    /**
     * 按 ID 批量获取用户简要信息。
     *
     * @param command
     *        查询命令
     * @return 用户简要信息列表（未命中的 ID 静默跳过）
     */
    List<ApiUserBriefResult> getUserBriefs(ApiGetUsersByIdsCommand command);

}
