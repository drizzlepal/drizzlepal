package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import com.drizzlepal.domains.auth.domain.port.PasswordEncoderDomainPort;

public class PasswordDomainValueObj extends AbstractDomainValueObject {

    /** 密码密文值。 */
    private String value;

    /**
     * 构造密码值对象。
     *
     * @param encode 已编码的密码密文
     */
    public PasswordDomainValueObj(String encode) {
        this.value = encode;
    }

    /**
     * 校验明文是否与密文匹配。
     *
     * @param oldPlainText 明文
     * @param encoder      密码编码器
     * @return 是否匹配
     */
    public boolean matches(String oldPlainText, PasswordEncoderDomainPort encoder) {
        return encoder.matches(oldPlainText, value);
    }

    /** 获取密码密文值。 */
    public String getValue() {
        return value;
    }

    /**
     * 从明文构造密码值对象。
     *
     * @param newPlainText 明文
     * @param encoder      密码编码器
     * @return 密码值对象
     */
    public static PasswordDomainValueObj fromPlainText(String newPlainText, PasswordEncoderDomainPort encoder) {
        return new PasswordDomainValueObj(encoder.encode(newPlainText));
    }

}
