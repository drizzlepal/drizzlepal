package com.drizzlepal.domains.auth.infrastructure.security;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.security.CurrentAccessTokenProvider;
import com.drizzlepal.commons.security.CurrentAuthentication;
import com.drizzlepal.commons.security.CurrentAuthenticationContext;
import com.drizzlepal.commons.security.CurrentAuthenticationProvider;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

/**
 * 当前认证信息提供器：从上下文中的 Bearer token 懒加载认证信息，并缓存在当前线程上下文中供其它领域复用。
 */
@Component
public class AuthCurrentAuthenticationProvider implements CurrentAuthenticationProvider {

    private final AuthApplicationService authApplicationService;

    private final CurrentAccessTokenProvider currentAccessTokenProvider;

    public AuthCurrentAuthenticationProvider(AuthApplicationService authApplicationService,
            CurrentAccessTokenProvider currentAccessTokenProvider) {
        this.authApplicationService = authApplicationService;
        this.currentAccessTokenProvider = currentAccessTokenProvider;
    }

    @Override
    public Optional<CurrentAuthentication> getCurrentAuthentication() {
        CurrentAuthentication existing = CurrentAuthenticationContext.get();
        if (existing != null) {
            return Optional.of(existing);
        }
        String accessToken = currentAccessTokenProvider.getAccessToken();
        if (accessToken == null) {
            return Optional.empty();
        }
        AuthenticationInfoResult result = authApplicationService
                .getAuthenticationInfo(new GetAuthenticationInfoCommand(accessToken));
        CurrentAuthentication authentication = map(result);
        CurrentAuthenticationContext.put(authentication);
        return Optional.of(authentication);
    }

    private CurrentAuthentication map(AuthenticationInfoResult result) {
        return new CurrentAuthentication(result.getUserId(), result.getUsername(), result.getSessionId(),
                result.getRoleIds(), result.getPermissionIds(), result.getResourceIds());
    }

}
