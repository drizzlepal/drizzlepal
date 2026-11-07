package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;

public class PasswordDomainValueObj extends AbstractDomainValueObject {

    /** 密码密文值。 */
    private String value;

    public PasswordDomainValueObj(String encode) {
        this.value = encode;
    }

    public boolean matches(String oldPlainText, PasswordEncoderDomainPort encoder) {
        return encoder.matches(oldPlainText, value);
    }

    public String getValue() {
        return value;
    }

    public static PasswordDomainValueObj fromPlainText(String newPlainText, PasswordEncoderDomainPort encoder) {
        return new PasswordDomainValueObj(encoder.encode(newPlainText));
    }

}
