package com.drizzlepal.commons.security;

/**
 * 权限检查器接口：定义权限校验的标准契约。
 *
 * <p>
 * 设计意图：
 * <ul>
 *   <li>切面（{@link com.drizzlepal.commons.security.aspect.PermissionAspect}）依赖接口，不依赖具体实现</li>
 *   <li>公共模块提供委托实现 {@link DelegatingPermissionChecker}，各业务域仅需提供 {@link PermissionDelegate}</li>
 *   <li>避免公共模块依赖业务模块，保持架构分层清晰</li>
 * </ul>
 *
 * @see com.drizzlepal.commons.security.aspect.PermissionAspect
 * @see com.drizzlepal.commons.security.annotation.RequirePermission
 */
@FunctionalInterface
public interface PermissionChecker {

    /**
     * 校验用户是否拥有指定资源权限。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码（建议格式：{@code domain:action}，如 {@code user:create}）
     * @return {@code true} 表示拥有权限，{@code false} 表示无权限
     */
    boolean isGranted(String userId, String resourceId);

    /**
     * 确保用户拥有指定资源权限，无权限时抛出 {@link PermissionDeniedException}。
     *
     * @param userId     用户 ID
     * @param resourceId 资源权限码
     * @throws PermissionDeniedException 权限不足
     */
    default void ensureGranted(String userId, String resourceId) {
        if (!isGranted(userId, resourceId)) {
            throw new PermissionDeniedException("无权访问资源: " + resourceId, resourceId);
        }
    }

    /**
     * 权限判定委托接口：由各业务域实现，注入具体的授权逻辑（如调用 AuthRpcApi）。
     *
     * <p>
     * 公共模块 {@link DelegatingPermissionChecker} 会委托此接口执行实际判定。
     * </p>
     */
    @FunctionalInterface
    interface PermissionDelegate {

        /**
         * 判定用户是否拥有指定资源权限。
         *
         * @param userId     用户 ID
         * @param resourceId 资源权限码
         * @return {@code true} 表示拥有权限
         */
        boolean isGranted(String userId, String resourceId);
    }

    /**
     * 委托实现：持有 {@link PermissionDelegate} 并转发调用。
     *
     * <p>
     * 由 {@link com.drizzlepal.domains.common.infrastructure.config.CommonInfrastructureAutoConfiguration}
     * 自动装配注册，前提是上下文中存在 {@link PermissionDelegate} Bean。
     * </p>
     */
    class DelegatingPermissionChecker implements PermissionChecker {

        /**
         * 权限判定委托。
         */
        private final PermissionDelegate delegate;

        /**
         * 构造委托权限检查器。
         *
         * @param delegate 权限判定委托
         */
        public DelegatingPermissionChecker(PermissionDelegate delegate) {
            this.delegate = delegate;
        }

        @Override
        public boolean isGranted(String userId, String resourceId) {
            return delegate.isGranted(userId, resourceId);
        }
    }
}
