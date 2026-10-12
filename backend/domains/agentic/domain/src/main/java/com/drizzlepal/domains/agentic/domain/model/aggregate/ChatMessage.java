package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRole;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Objects;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天消息实体。
 *
 * <p>
 * 属于某个会话的单条消息，不可变（仅追加，不修改）。
 * 角色区分 user / assistant / system。
 * 可选记录 token 消耗与扩展元数据（JSON 字符串）。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChatMessage extends AbstractAuditableAggregate {

    private MessageId id;

    private SessionId sessionId;

    private MessageRole role;

    private String content;

    private Integer tokens;

    private String metadata;

    /**
     * 全字段构造。
     */
    public ChatMessage(MessageId id, SessionId sessionId, MessageRole role,
                       String content, Integer tokens, String metadata) {
        this.id = id;
        this.sessionId = sessionId;
        this.role = role != null ? role : MessageRole.USER;
        this.content = textRequired(content, "消息内容不能为空");
        this.tokens = tokens;
        this.metadata = metadata;
    }

    /**
     * 创建用户消息。
     */
    public static ChatMessage createUserMessage(SessionId sessionId, String content) {
        return new ChatMessage(MessageId.newId(), sessionId, MessageRole.USER, content, null, null);
    }

    /**
     * 创建助手消息。
     */
    public static ChatMessage createAssistantMessage(SessionId sessionId, String content, Integer tokens) {
        return new ChatMessage(MessageId.newId(), sessionId, MessageRole.ASSISTANT, content, tokens, null);
    }

    /**
     * 创建系统消息。
     */
    public static ChatMessage createSystemMessage(SessionId sessionId, String content) {
        return new ChatMessage(MessageId.newId(), sessionId, MessageRole.SYSTEM, content, null, null);
    }

    /**
     * 是否为用户消息。
     */
    public boolean isUser() {
        return MessageRole.USER.equals(this.role);
    }

    /**
     * 是否为助手消息。
     */
    public boolean isAssistant() {
        return MessageRole.ASSISTANT.equals(this.role);
    }

    /**
     * 是否为系统消息。
     */
    public boolean isSystem() {
        return MessageRole.SYSTEM.equals(this.role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChatMessage that = (ChatMessage) o;
        return Objects.equals(this.id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    private static String textRequired(String value, String errorMessage) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMessage);
        }
        return value;
    }
}