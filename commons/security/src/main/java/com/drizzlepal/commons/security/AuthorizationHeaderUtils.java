package com.drizzlepal.commons.security;

public final class AuthorizationHeaderUtils {

    public static final String HTTP_HEADER = "Authorization";

    private static final String BEARER_PREFIX = "Bearer ";

    private AuthorizationHeaderUtils() {}

    public static String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }

}
