package com.drizzlepal.domains.agentic.domain.model.aggregate;

/** 会话状态枚举。 */
public enum SessionStatus {
    /** 活跃 */
    ACTIVE,
    /** 已归档（用户手动归档） */
    ARCHIVED,
    /** 已删除（软删除） */
    DELETED;

    /**
     * 从字符串解析状态，非法或空返回 null。
     */
    public static SessionStatus of(String value) {
        if (value == null) {
            return null;
        }
        try {
            return SessionStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean isArchived() {
        return this == ARCHIVED;
    }

    public boolean isDeleted() {
        return this == DELETED;
    }

    public boolean isUsable() {
        return this == ACTIVE;
    }
}