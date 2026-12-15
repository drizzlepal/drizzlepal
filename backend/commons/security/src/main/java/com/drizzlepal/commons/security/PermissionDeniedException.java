package com.drizzlepal.commons.security;

/**
 * 权限不足异常：由 {@link PermissionChecker} 或 {@link com.drizzlepal.commons.security.aspect.PermissionAspect} 抛出，
 * 表示当前用户缺少访问指定资源所需的权限。
 *
 * <p>
 * 全局异常处理器（通常在各业务域的 infrastructure 层）应捕获此异常并返回 HTTP 403 响应。
 * 也可被 {@link com.drizzlepal.domains.common.application.exception.AccessDeniedException} 包装或转换。
 */
public class PermissionDeniedException extends RuntimeException {

    /**
     * 缺少权限的资源标识。
     */
    private final String resourceId;

    /**
     * 构造权限不足异常。
     *
     * @param message    错误消息
     * @param resourceId 缺少权限的资源标识
     */
    public PermissionDeniedException(String message, String resourceId) {
        super(message);
        this.resourceId = resourceId;
    }

    /**
     * 构造权限不足异常。
     *
     * @param message    错误消息
     * @param resourceId 缺少权限的资源标识
     * @param cause      原因异常
     */
    public PermissionDeniedException(String message, String resourceId, Throwable cause) {
        super(message, cause);
        this.resourceId = resourceId;
    }

    /**
     * 获取缺少权限的资源标识。
     *
     * @return 资源标识
     */
    public String getResourceId() {
        return resourceId;
    }

}
