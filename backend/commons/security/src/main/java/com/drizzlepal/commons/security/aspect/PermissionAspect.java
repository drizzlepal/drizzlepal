package com.drizzlepal.commons.security.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

import com.drizzlepal.commons.security.PermissionAuditLogger;
import com.drizzlepal.commons.security.PermissionChecker;
import com.drizzlepal.commons.security.PermissionDeniedException;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.commons.security.annotation.RequirePermission;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 权限校验切面：拦截标注 {@link RequirePermission} 的方法，委托 {@link PermissionChecker} 校验权限。
 *
 * <p>
 * 设计要点：
 * <ol>
 * <li>切面本身不包含具体权限逻辑，仅负责拦截、解析注解、获取当前用户、委托校验</li>
 * <li>具体权限校验逻辑由各业务域实现 {@link PermissionChecker} 接口（通常在 application 服务中）</li>
 * <li>支持方法级和类级注解，方法级优先于类级；类级注解作为默认/兜底</li>
 * <li>校验失败抛出 {@link PermissionDeniedException}，由全局异常处理器转为 403 响应</li>
 * </ol>
 *
 * <p>
 * 使用示例：
 * 
 * <pre>{@code
 * // 方法级：需要 user:create 权限
 * &#64;RequirePermission("user:create")
 * &#64;PostMapping
 * public ResponseEntity<UserInfraResult> createUser(...) { ... }
 *
 * // 方法级：满足 user:read 或 user:admin 任一即可（OR 逻辑，默认）
 * &#64;RequirePermission(value = {"user:read", "user:admin"}, requireAll = false)
 * &#64;GetMapping
 * public ResponseEntity<UserPageInfraResult> listUsers(...) { ... }
 *
 * // 类级：整个 Controller 要求 admin 权限，方法可覆盖
 * &#64;RequirePermission("admin:access")
 * &#64;RestController
 * &#64;RequestMapping("/api/admin")
 * public class AdminController { ... }
 * }</pre>
 *
 * <p>
 * 切面通过 {@code SecurityAutoConfiguration} 注册为 Bean（而非组件扫描），以保证微服务独立部署
 * （仅扫描本域包）时注解同样生效。
 * </p>
 */
@Aspect
@RequiredArgsConstructor
@Slf4j
public class PermissionAspect {

    /**
     * 令牌上下文提供者：用于获取当前用户的访问令牌。
     */
    private final TokenContextProvider tokenContextProvider;

    /**
     * 权限检查器：由各业务域实现，用于校验用户是否拥有指定资源权限。
     */
    private final PermissionChecker permissionChecker;

    /**
     * 权限审计日志记录器：用于记录权限校验通过/拒绝事件。
     */
    private final PermissionAuditLogger permissionAuditLogger;

    /**
     * 环绕通知：校验方法上的 {@link RequirePermission} 注解。
     *
     * @param pjp               切入点
     * @param requirePermission 方法上的注解
     * @return 被拦截方法的返回值
     * @throws Throwable 被拦截方法抛出的异常
     */
    @Around("@annotation(requirePermission)")
    public Object checkMethodPermission(ProceedingJoinPoint pjp, RequirePermission requirePermission) throws Throwable {
        checkPermission(pjp, requirePermission);
        return pjp.proceed();
    }

    /**
     * 环绕通知：校验类上的 {@link RequirePermission} 注解，方法级注解优先（此通知不拦截已标注方法）。
     *
     * @param pjp               切入点
     * @param requirePermission 类上的注解
     * @return 被拦截方法的返回值
     * @throws Throwable 被拦截方法抛出的异常
     */
    @Around("@within(requirePermission) && !@annotation(com.drizzlepal.commons.security.annotation.RequirePermission)")
    public Object checkClassPermission(ProceedingJoinPoint pjp, RequirePermission requirePermission) throws Throwable {
        checkPermission(pjp, requirePermission);
        return pjp.proceed();
    }

    /**
     * 核心权限校验逻辑。
     *
     * @param pjp               切入点
     * @param requirePermission 权限注解
     * @throws PermissionDeniedException 权限不足
     */
    void checkPermission(ProceedingJoinPoint pjp, RequirePermission requirePermission) {
        // 解析权限码：优先使用 permissions()，兼容 value()
        String[] permissions = requirePermission.permissions().length > 0 ? requirePermission.permissions()
                : requirePermission.value();

        if (permissions.length == 0) {
            log.debug("权限注解未指定权限码，跳过校验: {}", pjp.getSignature());
            return;
        }

        // 获取权限主体：固定主体优先，否则取当前登录用户
        // 当上下文无访问令牌（如异步日志线程、内部系统调用）时，回退到匿名访客主体，
        // 由匿名角色的系统支撑权限（system.support.permission，含 api.admin.audit.log 等）
        // 统一鉴权，避免内部基础设施调用因无令牌而误报权限错误。
        String userId = requirePermission.subject().isEmpty()
                ? tokenContextProvider.getUserId().orElse("anonymous.user")
                : requirePermission.subject();

        boolean requireAll = requirePermission.requireAll();
        String customMessage = requirePermission.message();

        if (requireAll) {
            // AND 逻辑：必须同时拥有所有权限
            for (String permission : permissions) {
                if (!permissionChecker.isGranted(userId, permission)) {
                    String message = customMessage.isEmpty() ? "无权访问资源: " + permission + "（需同时满足所有权限）" : customMessage;
                    permissionAuditLogger.logDenied(userId, permission, message);
                    throw new PermissionDeniedException(message, permission);
                }
            }
            permissionAuditLogger.logGranted(userId, String.join(",", permissions), "全部权限校验通过（AND 逻辑）");
        } else {
            // OR 逻辑：满足任意一个权限即通过
            boolean granted = false;
            String grantedPermission = null;
            for (String permission : permissions) {
                if (permissionChecker.isGranted(userId, permission)) {
                    granted = true;
                    grantedPermission = permission;
                    break;
                }
            }
            if (!granted) {
                String message = customMessage.isEmpty() ? "无权访问资源，需要以下权限之一: " + String.join(", ", permissions)
                        : customMessage;
                permissionAuditLogger.logDenied(userId, String.join(",", permissions), message);
                throw new PermissionDeniedException(message, String.join(",", permissions));
            }
            permissionAuditLogger.logGranted(userId, grantedPermission, "权限校验通过（OR 逻辑）");
        }
    }

}
