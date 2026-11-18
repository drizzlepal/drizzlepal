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
     * 签发匿名访客令牌：未登录访问者可直接获取，令牌主体为 {@code anonymous.user}，
     * 权限按「匿名访客」角色实时解析（令牌本身只承载身份）。
     *
     * @return 匿名访客访问令牌（无刷新令牌）
     */
    AuthTokenAppDto issueAnonymousToken();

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
