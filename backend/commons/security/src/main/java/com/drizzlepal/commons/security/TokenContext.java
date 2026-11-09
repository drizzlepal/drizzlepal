package com.drizzlepal.commons.security;

import java.util.function.Supplier;

/**
 * 当前访问令牌载荷上下文：线程级缓存，保证同一线程内令牌只解析一次。
 */
public final class TokenContext {

    /**
     * 当前线程的访问令牌载荷持有器，保证同一线程内令牌只解析一次。
     */
    private static final ThreadLocal<AccessToken> HOLDER = new ThreadLocal<>();

    private TokenContext() {}

    /**
     * 获取当前线程的访问令牌载荷。
     *
     * @return 访问令牌载荷，未设置时返回 null
     */
    public static AccessToken get() {
        return HOLDER.get();
    }

    /**
     * 将访问令牌载荷放入当前线程上下文。
     *
     * @param token
     *        访问令牌载荷，为 null 时等同于 {@link #clear()}
     */
    public static void put(AccessToken token) {
        if (token == null) {
            clear();
            return;
        }
        HOLDER.set(token);
    }

    /**
     * 清除当前线程的访问令牌载荷。
     */
    public static void clear() {
        HOLDER.remove();
    }

    /**
     * 在指定令牌上下文中执行操作，操作完成后恢复原始上下文。
     *
     * @param token
     *        临时使用的访问令牌载荷
     * @param action
     *        需要在令牌上下文中执行的操作
     * @param <T>
     *        操作返回值类型
     * @return 操作的返回值
     */
    public static <T> T withToken(AccessToken token, Supplier<T> action) {
        AccessToken previous = get();
        put(token);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                clear();
            } else {
                put(previous);
            }
        }
    }

}
