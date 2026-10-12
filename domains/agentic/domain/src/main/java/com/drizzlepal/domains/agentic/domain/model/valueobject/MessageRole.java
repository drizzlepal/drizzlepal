package com.drizzlepal.domains.agentic.domain.model.valueobject;

/** 消息角色枚举。 */
public enum MessageRole {
    /** 用户消息 */
    USER,
    /** 助手回复 */
    ASSISTANT,
    /** 系统消息 */
    SYSTEM;

    /**
     * 从字符串解析角色，非法或空返回 null。
     */
    public static MessageRole of(String value) {
        if (value == null) {
            return null;
        }
        try {
            return MessageRole.valueOf(value.toUpperCase());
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