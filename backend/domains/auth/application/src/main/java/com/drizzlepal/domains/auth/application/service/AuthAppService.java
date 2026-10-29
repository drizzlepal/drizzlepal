package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.AuthTokenAppDto;
import com.drizzlepal.domains.auth.application.dto.AuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.GetAuthenticationInfoAppDto;
import com.drizzlepal.domains.auth.application.dto.LoginAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAllAppDto;
import com.drizzlepal.domains.auth.application.dto.LogoutAppDto;
import com.drizzlepal.domains.auth.application.dto.RefreshAccessTokenAppDto;

public interface AuthAppService extends ApplicationService {

    AuthenticationInfoAppDto getAuthenticationInfo(GetAuthenticationInfoAppDto command);

    AuthTokenAppDto login(LoginAppDto command);

    AuthTokenAppDto refresh(RefreshAccessTokenAppDto command);

    void logout(LogoutAppDto command);

    void logoutAll(LogoutAllAppDto command);

}
