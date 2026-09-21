package com.drizzlepal.domains.auth.api.service;

import com.drizzlepal.domains.common.api.service.ApiService;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.command.ApiResolveResourceAccessCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.result.ApiResourceAccessResult;

public interface AuthApiService extends ApiService {

    ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command);

    ApiResourceAccessResult resolveResourceAccess(ApiResolveResourceAccessCommand command);

}
