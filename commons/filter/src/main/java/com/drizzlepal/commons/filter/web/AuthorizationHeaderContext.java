package com.drizzlepal.commons.filter.web;

import java.util.function.Supplier;

/**
 * Authorization 请求头上下文：在同一线程内保存当前请求/调用链的 Authorization 值，供 Dubbo 消费端透传到下游。
 */
public final class AuthorizationHeaderContext {

    /** HTTP Authorization 请求头名称。 */
    public static final String HTTP_HEADER = "Authorization";

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private AuthorizationHeaderContext() {}

    /** 读取当前线程的 Authorization 请求头。 */
    public static String get() {
        return HOLDER.get();
    }

    /** 写入当前线程的 Authorization 请求头（空白值忽略）。 */
    public static String put(String authorization) {
        if (isBlank(authorization)) {
            return null;
        }
        HOLDER.set(authorization);
        return authorization;
    }

    /** 清理当前线程的 Authorization 请求头。 */
    public static void clear() {
        HOLDER.remove();
    }

    /** 在指定 Authorization 上下文内执行操作，结束后恢复原值。 */
    public static <T> T withAuthorization(String authorization, Supplier<T> action) {
        String previous = get();
        if (isBlank(authorization)) {
            clear();
        } else {
            put(authorization);
        }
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

    /** 在指定 Authorization 上下文内执行操作，结束后恢复原值。 */
    public static void withAuthorization(String authorization, Runnable action) {
        withAuthorization(authorization, () -> {
            action.run();
            return null;
        });
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

}
