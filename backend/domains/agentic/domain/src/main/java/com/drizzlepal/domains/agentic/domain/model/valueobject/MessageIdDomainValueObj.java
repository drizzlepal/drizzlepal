package com.drizzlepal.domains.agentic.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.AbstractDomainValueObject;

import java.util.Objects;
import java.util.UUID;

/** 消息标识值对象。 */
public class MessageIdDomainValueObj extends AbstractDomainValueObject {

    /** 消息 ID 值。 */
    private final UUID value;

    /**
     * 构造消息标识。
     */
    public MessageIdDomainValueObj(UUID value) {
        if (value == null) {
            throw new IllegalArgumentException("MessageIdDomainValueObj value 不能为空");
        }
        this.value = value;
    }

    /** 获取消息 ID 值。 */
    public UUID getValue() {
        return value;
    }

    /** 生成新的消息标识。 */
    public static MessageIdDomainValueObj newId() {
        return new MessageIdDomainValueObj(UUID.randomUUID());
    }

    /** 根据 UUID 创建消息标识。 */
    public static MessageIdDomainValueObj of(UUID value) {
        return new MessageIdDomainValueObj(value);
    }

    /** 根据字符串创建消息标识。 */
    public static MessageIdDomainValueObj of(String value) {
        return new MessageIdDomainValueObj(UUID.fromString(value));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        MessageIdDomainValueObj messageId = (MessageIdDomainValueObj) o;
        return Objects.equals(value, messageId.value);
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