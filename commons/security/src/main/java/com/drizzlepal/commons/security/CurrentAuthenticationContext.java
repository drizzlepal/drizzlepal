package com.drizzlepal.commons.security;

import java.util.function.Supplier;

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

}
