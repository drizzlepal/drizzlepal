package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoder;

public class Password extends AbstractDomainValueObject {

    private String value;

    public Password(String encode) {
        this.value = encode;
    }

    public boolean matches(String oldPlainText, PasswordEncoder encoder) {
        return encoder.matches(oldPlainText, value);
    }

    public String getValue() {
        return value;
    }

    public static Password fromPlainText(String newPlainText, PasswordEncoder encoder) {
        return new Password(encoder.encode(newPlainText));
    }

}
