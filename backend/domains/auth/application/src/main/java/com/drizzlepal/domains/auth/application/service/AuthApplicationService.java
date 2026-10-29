package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.AuthTokenResult;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoResult;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.dto.LoginCommand;
import com.drizzlepal.domains.auth.application.dto.LogoutAllCommand;
import com.drizzlepal.domains.auth.application.dto.LogoutCommand;
import com.drizzlepal.domains.auth.application.dto.RefreshAccessTokenCommand;

public interface AuthApplicationService extends ApplicationService {

    AuthenticationInfoResult getAuthenticationInfo(GetAuthenticationInfoCommand command);

    AuthTokenResult login(LoginCommand command);

    AuthTokenResult refresh(RefreshAccessTokenCommand command);

    void logout(LogoutCommand command);

    void logoutAll(LogoutAllCommand command);

}
