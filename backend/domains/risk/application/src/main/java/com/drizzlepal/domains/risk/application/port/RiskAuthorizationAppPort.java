package com.drizzlepal.domains.risk.application.port;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * risk 域授权端口：管理端日志查询的功能权限判定由 auth 域提供，微服务形态经 Dubbo 门面完成校验。
 */
public interface RiskAuthorizationAppPort extends ApplicationPort {

    /**
     * 校验用户是否拥有指定资源权限，无权限抛
     * {@link com.drizzlepal.domains.common.application.exception.AccessDeniedException}。
     *
     * @param userId
     *        用户 ID
     * @param resourceId
     *        资源编码（如 {@code api.admin.risk.rules.page}）
     */
    void ensureResourceGranted(String userId, String resourceId);

    /**
     * 判定用户是否拥有指定资源权限（不抛异常）。
     *
     * @param userId
     *        用户 ID
     * @param resourceId
     *        资源编码
     * @return 是否放行
     */
    boolean isResourceGranted(String userId, String resourceId);
}
