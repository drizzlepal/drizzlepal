package com.drizzlepal.domains.audit.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/**
 * 认证与授权审计事件类型常量：覆盖认证过程（登录/登出/令牌刷新）与授权过程
 * （权限检查/资源访问/数据权限/用户作用域），与 commons/logging 的
 * {@code AuditLogOutputStrategy} 及 common-domain 的 {@code DomainLogger} 端口常量口径一致。
 */
public final class AuthAuditEventTypeDomainValueObj implements DomainValueObject {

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

    /** 资源权限检查通过（ensureResourceGranted 未抛异常）。 */
    public static final String PERMISSION_GRANTED = "PERMISSION_GRANTED";

    /** 资源访问授权（resolveResourceAccess 返回 granted=true）。 */
    public static final String RESOURCE_ACCESS_GRANTED = "RESOURCE_ACCESS_GRANTED";

    /** 数据权限范围解析成功（resolveDataScopeFilter 正常返回）。 */
    public static final String DATA_SCOPE_RESOLVED = "DATA_SCOPE_RESOLVED";

    /** 用户作用域检查通过（ensureUserScope 未抛异常）。 */
    public static final String USER_SCOPE_CHECKED = "USER_SCOPE_CHECKED";

    private AuthAuditEventTypeDomainValueObj() {}
}
