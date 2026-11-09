package com.drizzlepal.domains.auth.domain.port;

import com.drizzlepal.domains.common.domain.port.DomainPort;

/** 密码编码器端口。 */
public interface PasswordEncoderDomainPort extends DomainPort {

    /** 对明文进行编码。 */
    String encode(String plainText);

    /** 校验明文是否与哈希匹配。 */
    boolean matches(String plainText, String hash);

}
