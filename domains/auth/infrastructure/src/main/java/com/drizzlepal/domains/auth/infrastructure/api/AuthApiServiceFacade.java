package com.drizzlepal.domains.auth.infrastructure.api;

import org.apache.dubbo.config.annotation.DubboService;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

@DubboService
public class AuthApiServiceFacade implements AuthApiService {

    private final AuthApplicationService authApplicationService;

    public AuthApiServiceFacade(AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    @Override
    public ApiAuthenticationInfoResult getAuthenticationInfo(ApiGetAuthenticationInfoCommand command) {
        AuthenticationInfoResult result = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoCommand(command.getAccessToken()));
        return new ApiAuthenticationInfoResult(result.getUserId(), result.getUsername(), result.getSessionId(),
                result.getRoleIds(), result.getPermissionIds(), result.getResourceIds());
    }

}
