package com.drizzlepal.domains.agentic.application.authorization;

import com.drizzlepal.domains.common.application.port.ApplicationPort;

/**
 * Agentic 域授权端口：功能权限判定由 auth 域提供，微服务形态经 Dubbo 门面完成校验。
 */
public interface AgenticAuthorizationPort extends ApplicationPort {

    /**
     * 校验用户是否拥有指定资源权限。
     *
     * @param userId
     *        用户ID
     * @param resourceId
     *        资源ID（如 {@code api.agentic.providers.create}）
     * @throws com.drizzlepal.domains.common.application.exception.AccessDeniedException
     *         无权限时抛出
     */
    void ensureResourceGranted(String userId, String resourceId);

    /**
     * 判定用户是否拥有指定资源权限。
     *
     * @param userId
     *        用户ID
     * @param resourceId
     *        资源ID
     * @return 是否授权
     */
    boolean isResourceGranted(String userId, String resourceId);
}