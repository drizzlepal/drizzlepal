package com.drizzlepal.domains.auth.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;

public class SessionIdDomainValueObj extends AbstractDomainValueObject {

    /** 会话 ID 值。 */
    private final String value;

    /**
     * 构造会话ID。
     *
     * @param value
     *        会话标识值
     */
    public SessionIdDomainValueObj(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("会话ID不能为空");
        }
        this.value = value;
    }

    /** 获取会话 ID 值。 */
    public String getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        SessionIdDomainValueObj sessionId = (SessionIdDomainValueObj) o;
        return Objects.equals(value, sessionId.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

}
