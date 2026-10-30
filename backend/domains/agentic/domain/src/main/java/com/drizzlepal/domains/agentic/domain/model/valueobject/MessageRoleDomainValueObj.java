package com.drizzlepal.domains.agentic.domain.model.valueobject;

import com.drizzlepal.domains.common.domain.model.valueobject.DomainValueObject;

/** 消息角色枚举。 */
public enum MessageRoleDomainValueObj implements DomainValueObject {
    /** 用户消息 */
    USER,
    /** 助手回复 */
    ASSISTANT,
    /** 系统消息 */
    SYSTEM;

    /**
     * 从字符串解析角色，非法或空返回 null。
     */
    public static MessageRoleDomainValueObj of(String value) {
        if (value == null) {
            return null;
        }
        try {
            return MessageRoleDomainValueObj.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isUser() {
        return this == USER;
    }

    public boolean isAssistant() {
        return this == ASSISTANT;
    }

    public boolean isSystem() {
        return this == SYSTEM;
    }
}