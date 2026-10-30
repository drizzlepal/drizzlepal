package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

public interface PasswordEncoderDomainPort extends DomainPort {
    String encode(String plainText);

    boolean matches(String plainText, String hash);
}
