package com.drizzlepal.commons.filter.auth;

import java.util.function.Supplier;

/**
 * 当前认证信息上下文：基于 ThreadLocal 保存当前请求/调用链的已解析认证结果，避免同一线程内重复解 token。
 */
public final class CurrentAuthenticationContext {

    private static final ThreadLocal<CurrentAuthentication> HOLDER = new ThreadLocal<>();

    private CurrentAuthenticationContext() {}

    public static CurrentAuthentication get() {
        return HOLDER.get();
    }

    public static void put(CurrentAuthentication authentication) {
        if (authentication == null) {
            clear();
            return;
        }
        HOLDER.set(authentication);
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static <T> T withAuthentication(CurrentAuthentication authentication, Supplier<T> action) {
        CurrentAuthentication previous = get();
        put(authentication);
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

    public static void withAuthentication(CurrentAuthentication authentication, Runnable action) {
        withAuthentication(authentication, () -> {
            action.run();
            return null;
        });
    }

}
