package com.drizzlepal.commons.security;

import java.util.Optional;

public interface CurrentAuthenticationProvider {

    Optional<CurrentAuthentication> getCurrentAuthentication();

    default CurrentAuthentication requireCurrentAuthentication() {
        return getCurrentAuthentication()
                .orElseThrow(() -> new IllegalStateException("Current authentication not found"));
    }

}
