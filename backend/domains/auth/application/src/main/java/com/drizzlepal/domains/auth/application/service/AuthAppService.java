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

    /** 查询认证信息。 */
    AuthenticationInfoAppDto getAuthenticationInfo(GetAuthenticationInfoAppDto command);

    /**
     * 查询匿名访客的认证信息：未携带令牌的请求按「匿名访客」角色解析角色/权限/资源码。
     *
     * @return 匿名访客认证信息（sessionId 为空串）
     */
    AuthenticationInfoAppDto getAnonymousAuthenticationInfo();

    /** 登录。 */
    AuthTokenAppDto login(LoginAppDto command);

    /** 刷新访问令牌。 */
    AuthTokenAppDto refresh(RefreshAccessTokenAppDto command);

    /** 登出。 */
    void logout(LogoutAppDto command);

    /** 全部登出。 */
    void logoutAll(LogoutAllAppDto command);

}
