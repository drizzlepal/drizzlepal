package com.drizzlepal.domains.auth.domain.port;

public interface RefreshTokenHasher {

    String hash(String token);

}
