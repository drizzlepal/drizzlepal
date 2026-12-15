package com.drizzlepal.commons.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限校验注解：标注在需要权限控制的方法上，由 AOP 切面拦截并校验当前用户是否拥有指定资源权限。
 *
 * <p>
 * 支持单个权限或多个权限（满足其中一个即通过），也可配合 {@code requireAll} 要求同时满足所有权限。
 * </p>
 *
 * <p>
 * 示例：
 * <pre>{@code
 * @RequirePermission("user:create")
 * public ResponseEntity<UserInfraResult> createUser(...) { ... }
 *
 * @RequirePermission(value = {"user:read", "user:admin"}, requireAll = false)
 * public ResponseEntity<UserPageInfraResult> listUsers(...) { ... }
 * }</pre>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 资源权限码，支持单个或多个。
     *
     * <p>
     * 格式建议：{@code domain:action}，如 {@code user:create}、{@code schedule:read}。
     *
     * @return 资源权限码数组
     */
    String[] value() default {};

    /**
     * 别名，与 {@link #value()} 等价，便于单值写法 {@code @RequirePermission("user:create")}。
     *
     * @return 资源权限码数组
     */
    String[] permissions() default {};

    /**
     * 是否要求同时满足所有权限（AND 逻辑）。
     *
     * <p>
     * {@code false}（默认）：满足任意一个权限即通过（OR 逻辑）。
     * {@code true}：必须同时拥有所有指定权限（AND 逻辑）。
     *
     * @return 是否要求全部权限
     */
    boolean requireAll() default false;

    /**
     * 校验失败时的错误消息，为空则使用默认消息。
     *
     * @return 自定义错误消息
     */
    String message() default "";

    /**
     * 固定权限主体（用户 ID）。
     *
     * <p>
     * 为空（默认）时使用当前登录用户；非空时始终以该主体身份校验，例如校验匿名访客是否仍持有公开只读资源权限。
     * </p>
     *
     * @return 固定权限主体用户 ID
     */
    String subject() default "";

}
