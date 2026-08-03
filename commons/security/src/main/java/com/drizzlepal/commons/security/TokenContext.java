package com.drizzlepal.commons.security;

import java.util.function.Supplier;

/**
 * 当前访问令牌载荷上下文：线程级缓存，保证同一线程内令牌只解析一次。
 */
public final class TokenContext {

    private static final ThreadLocal<AccessToken> HOLDER = new ThreadLocal<>();

    private TokenContext() {}

    public static AccessToken get() {
        return HOLDER.get();
    }

    public static void put(AccessToken token) {
        if (token == null) {
            clear();
            return;
        }
        HOLDER.set(token);
    }

    public static void clear() {
        HOLDER.remove();
    }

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
