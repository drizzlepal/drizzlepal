package com.drizzlepal.domains.auth.application.model;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.time.Duration;
import com.drizzlepal.domains.common.application.model.ApplicationModel;

public class AuthTokenPolicyAppModel extends AbstractDomainValueObject implements ApplicationModel {

    /**
     * 访问令牌有效期
     */
    private final Duration accessTokenTtl;

    /**
     * 刷新令牌有效期
     */
    private final Duration refreshTokenTtl;

    /**
     * 会话有效期
     */
    private final Duration sessionTtl;

    /**
     * 构造令牌策略。
     *
     * @param accessTokenTtl
     *        访问令牌有效期
     * @param refreshTokenTtl
     *        刷新令牌有效期
     * @param sessionTtl
     *        会话有效期
     */
    public AuthTokenPolicyAppModel(Duration accessTokenTtl, Duration refreshTokenTtl, Duration sessionTtl) {
        this.accessTokenTtl = accessTokenTtl;
        this.refreshTokenTtl = refreshTokenTtl;
        this.sessionTtl = sessionTtl;
    }

    /** 获取访问令牌有效期。 */
    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    /** 获取刷新令牌有效期。 */
    public Duration getRefreshTokenTtl() {
        return refreshTokenTtl;
    }

    /** 获取会话有效期。 */
    public Duration getSessionTtl() {
        return sessionTtl;
    }

}
