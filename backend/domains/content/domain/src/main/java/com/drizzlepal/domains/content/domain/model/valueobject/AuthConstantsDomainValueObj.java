package com.drizzlepal.domains.content.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * auth 域跨域公共常量。
 */
public final class AuthConstantsDomainValueObj implements DomainValueObject {

    /**
     * 匿名（未登录）用户固定 ID。该用户在 auth 域种子（auth-0004-anonymous-seed）中以 {@code INACTIVE}
     * 状态落库，不可登录；匿名只读能力经 auth 域 RBAC 控制。
     */
    public static final String ANONYMOUS_USER_ID = "anonymous.user";

    private AuthConstantsDomainValueObj() {}

}
