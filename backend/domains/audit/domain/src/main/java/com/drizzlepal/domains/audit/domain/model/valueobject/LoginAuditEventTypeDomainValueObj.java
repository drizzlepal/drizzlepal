package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 认证事件类型常量：与前端登录日志筛选一致。
 */
public final class LoginAuditEventTypeDomainValueObj implements DomainValueObject {

    /** 登录成功。 */
    public static final String LOGIN_SUCCESS = "LOGIN_SUCCESS";

    /** 登录失败（密码错误/账号不存在/账号停用）。 */
    public static final String LOGIN_FAIL = "LOGIN_FAIL";

    /** 登录失败（账号锁定）。 */
    public static final String LOGIN_LOCKED = "LOGIN_LOCKED";

    /** 退出登录（单会话）。 */
    public static final String LOGOUT = "LOGOUT";

    /** 退出全部登录。 */
    public static final String LOGOUT_ALL = "LOGOUT_ALL";

    /** 刷新令牌被拒（过期/吊销/会话失效）。 */
    public static final String REFRESH_REJECT = "REFRESH_REJECT";

    private LoginAuditEventTypeDomainValueObj() {}
}
