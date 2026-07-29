package com.drizzlepal.domains.auth.infrastructure.api;

import org.springframework.stereotype.Service;

import com.drizzlepal.domains.auth.api.command.ApiGetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.api.result.ApiAuthenticationInfoResult;
import com.drizzlepal.domains.auth.api.service.AuthApiService;
import com.drizzlepal.domains.auth.domain.application.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.domain.application.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.domain.application.service.AuthApplicationService;

@Service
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
