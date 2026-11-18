package com.drizzlepal.commons.security;

/**
 * 匿名访客主体。
 *
 * <p>
 * 未携带访问令牌的请求统一按该主体参与鉴权：它是 auth 域里一个真实存在的
 * 用户记录（{@code users.id = anonymous.user}，状态 INACTIVE，不可登录），
 * 通过 {@code user_roles} 绑定「匿名访客」角色，因此授权走的是与登录用户
 * 完全相同的 RBAC 链路 —— 给匿名角色加资源码即刻对访客生效，
 * 没加则照常 403（{@code 无权访问资源: api.x.y}）。
 * </p>
 */
public final class AnonymousPrincipal {

    /**
     * 匿名访客用户 ID（与 auth 域种子数据一致）。
     */
    public static final String USER_ID = "anonymous.user";

    /**
     * 匿名访客展示名。
     */
    public static final String USERNAME = "anonymous";

    /**
     * 匿名访客令牌的会话标识（不落会话表，仅用于区分「未登录」与真实会话）。
     */
    public static final String SESSION_ID = "anonymous-session";

    private AnonymousPrincipal() {
    }

}
