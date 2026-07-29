package com.drizzlepal.domains.auth.domain.application.service;

import com.drizzlepal.domains.auth.domain.application.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.domain.application.command.LoginCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutAllCommand;
import com.drizzlepal.domains.auth.domain.application.command.LogoutCommand;
import com.drizzlepal.domains.auth.domain.application.command.RefreshAccessTokenCommand;
import com.drizzlepal.domains.auth.domain.application.result.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.domain.application.result.AuthTokenResult;

public interface AuthApplicationService {

    AuthenticationInfoResult getAuthenticationInfo(GetAuthenticationInfoCommand command);

    AuthTokenResult login(LoginCommand command);

    AuthTokenResult refresh(RefreshAccessTokenCommand command);

    void logout(LogoutCommand command);

    void logoutAll(LogoutAllCommand command);

}
