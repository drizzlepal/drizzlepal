package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.command.LoginCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.application.service.command.LogoutCommand;
import com.drizzlepal.domains.auth.application.service.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthTokenResult;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

public interface AuthApplicationService extends ApplicationService {

    AuthenticationInfoResult getAuthenticationInfo(GetAuthenticationInfoCommand command);

    AuthTokenResult login(LoginCommand command);

    AuthTokenResult refresh(RefreshAccessTokenCommand command);

    void logout(LogoutCommand command);

    void logoutAll(LogoutAllCommand command);

}
