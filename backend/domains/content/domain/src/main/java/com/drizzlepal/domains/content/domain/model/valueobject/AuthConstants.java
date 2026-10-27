package com.drizzlepal.domains.content.domain.model.valueobject;

/**
 * auth 域跨域公共常量。
 */
public final class AuthConstants {

    /**
     * 匿名（未登录）用户固定 ID。该用户在 auth 域种子（auth-0004-anonymous-seed）中以 {@code INACTIVE}
     * 状态落库，不可登录；匿名只读能力经 auth 域 RBAC 控制。
     */
    public static final String ANONYMOUS_USER_ID = "anonymous.user";

    private AuthConstants() {}

}
