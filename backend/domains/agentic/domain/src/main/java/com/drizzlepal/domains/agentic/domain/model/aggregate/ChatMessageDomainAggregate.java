package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.Objects;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 聊天消息实体。
 *
 * <p>
 * 属于某个会话的单条消息，不可变（仅追加，不修改）。 角色区分 user / assistant / system。 可选记录 token
 * 消耗与扩展元数据（JSON 字符串）。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ChatMessageDomainAggregate extends AbstractAuditableAggregate {

    /** 消息 ID。 */
    private MessageIdDomainValueObj id;

    /** 所属会话 ID。 */
    private SessionIdDomainValueObj sessionId;

    /** 消息角色（user/assistant/system）。 */
    private MessageRoleDomainValueObj role;

    /** 消息正文内容。 */
    private String content;

    /** 消耗的 token 数量。 */
    private Integer tokens;

    /** 扩展元数据（JSON 字符串）。 */
    private String metadata;

    /**
     * 全字段构造。
     */
    public ChatMessageDomainAggregate(MessageIdDomainValueObj id, SessionIdDomainValueObj sessionId,
            MessageRoleDomainValueObj role, String content, Integer tokens, String metadata) {
        this.id = id;
        this.sessionId = sessionId;
        this.role = role != null ? role : MessageRoleDomainValueObj.USER;
        this.content = textRequired(content, "消息内容不能为空");
        this.tokens = tokens;
        this.metadata = metadata;
    }

    /**
     * 创建用户消息。
     */
    public static ChatMessageDomainAggregate createUserMessage(SessionIdDomainValueObj sessionId, String content) {
        return new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(), sessionId,
                MessageRoleDomainValueObj.USER, content, null, null);
    }

    /**
     * 创建助手消息。
     */
    public static ChatMessageDomainAggregate createAssistantMessage(SessionIdDomainValueObj sessionId, String content,
            Integer tokens) {
        return new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(), sessionId,
                MessageRoleDomainValueObj.ASSISTANT, content, tokens, null);
    }

    /**
     * 创建系统消息。
     */
    public static ChatMessageDomainAggregate createSystemMessage(SessionIdDomainValueObj sessionId, String content) {
        return new ChatMessageDomainAggregate(MessageIdDomainValueObj.newId(), sessionId,
                MessageRoleDomainValueObj.SYSTEM, content, null, null);
    }

    /**
     * 是否为用户消息。
     */
    public boolean isUser() {
        return MessageRoleDomainValueObj.USER.equals(this.role);
    }

    /**
     * 是否为助手消息。
     */
    public boolean isAssistant() {
        return MessageRoleDomainValueObj.ASSISTANT.equals(this.role);
    }

    /**
     * 是否为系统消息。
     */
    public boolean isSystem() {
        return MessageRoleDomainValueObj.SYSTEM.equals(this.role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        ChatMessageDomainAggregate that = (ChatMessageDomainAggregate) o;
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