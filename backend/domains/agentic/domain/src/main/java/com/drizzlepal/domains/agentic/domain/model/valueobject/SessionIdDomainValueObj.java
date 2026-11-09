package com.drizzlepal.domains.agentic.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;
import java.util.UUID;

/** 会话标识值对象。 */
public class SessionIdDomainValueObj extends AbstractDomainValueObject {

    /** 会话 ID 值。 */
    private final UUID value;

    /**
     * 构造会话标识。
     */
    public SessionIdDomainValueObj(UUID value) {
        if (value == null) {
            throw new IllegalArgumentException("SessionIdDomainValueObj value 不能为空");
        }
        this.value = value;
    }

    /** 获取会话 ID 值。 */
    public UUID getValue() {
        return value;
    }

    /** 生成新的会话标识。 */
    public static SessionIdDomainValueObj newId() {
        return new SessionIdDomainValueObj(UUID.randomUUID());
    }

    /** 根据 UUID 创建会话标识。 */
    public static SessionIdDomainValueObj of(UUID value) {
        return new SessionIdDomainValueObj(value);
    }

    /** 根据字符串创建会话标识。 */
    public static SessionIdDomainValueObj of(String value) {
        return new SessionIdDomainValueObj(UUID.fromString(value));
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

    @Override
    public String toString() {
        return value.toString();
    }
}