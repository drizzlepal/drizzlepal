package com.drizzlepal.domains.auth.application.port;

public interface RefreshTokenHasher {

    String hash(String token);

}
