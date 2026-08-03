package com.drizzlepal.domains.auth.infrastructure.security;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.drizzlepal.commons.filter.auth.CurrentAuthentication;
import com.drizzlepal.commons.filter.auth.CurrentAuthenticationContext;
import com.drizzlepal.commons.filter.auth.CurrentAuthenticationProvider;
import com.drizzlepal.commons.filter.web.AuthorizationHeaderContext;
import com.drizzlepal.domains.auth.application.service.AuthApplicationService;
import com.drizzlepal.domains.auth.application.service.command.GetAuthenticationInfoCommand;
import com.drizzlepal.domains.auth.application.service.result.AuthenticationInfoResult;

/**
 * 当前认证信息提供器：从上下文中的 Bearer token 懒加载认证信息，并缓存在当前线程上下文中供其它领域复用。
 */
@Component
public class AuthCurrentAuthenticationProvider implements CurrentAuthenticationProvider {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthApplicationService authApplicationService;

    public AuthCurrentAuthenticationProvider(AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    @Override
    public Optional<CurrentAuthentication> getCurrentAuthentication() {
        CurrentAuthentication existing = CurrentAuthenticationContext.get();
        if (existing != null) {
            return Optional.of(existing);
        }
        String accessToken = extractBearerToken(AuthorizationHeaderContext.get());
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

    private String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

}
