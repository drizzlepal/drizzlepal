package com.drizzlepal.domains.auth.domain.port;

public interface PasswordEncoder {
    String encode(String plainText);

    boolean matches(String plainText, String hash);
}
