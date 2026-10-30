package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRoleDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderIdDomainValueObj;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionIdDomainValueObj;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会话聚合根。
 *
 * <p>
 * 封装用户与特定模型提供商之间的对话上下文。
 * 会话包含标题、关联的提供商、模型、状态及消息列表。
 * 消息按时间顺序追加，不可修改（仅追加模式）。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SessionDomainAggregate extends AbstractAuditableAggregate {

    private SessionIdDomainValueObj id;

    private String title;

    private ProviderIdDomainValueObj providerId;

    private String model;

    private String userId;

    private SessionStatusDomainAggregate status;

    private int messageCount;

    private final List<ChatMessageDomainAggregate> messages = new ArrayList<>();

    /**
     * 全字段构造。
     */
    public SessionDomainAggregate(SessionIdDomainValueObj id, String title, ProviderIdDomainValueObj providerId, String model,
                   String userId, SessionStatusDomainAggregate status, int messageCount) {
        this.id = id;
        this.title = textRequired(title, "会话标题不能为空");
        this.providerId = providerId;
        this.model = model;
        this.userId = textRequired(userId, "用户ID不能为空");
        this.status = status != null ? status : SessionStatusDomainAggregate.ACTIVE;
        this.messageCount = Math.max(messageCount, 0);
    }

    /**
     * 创建新会话。
     */
    public static SessionDomainAggregate create(String title, ProviderIdDomainValueObj providerId, String model, String userId) {
        SessionDomainAggregate session = new SessionDomainAggregate(
                SessionIdDomainValueObj.newId(),
                title,
                providerId,
                model,
                userId,
                SessionStatusDomainAggregate.ACTIVE,
                0
        );
        session.markCreated(userId);
        return session;
    }

    /**
     * 更新会话标题。
     */
    public void updateTitle(String title) {
        this.title = textRequired(title, "会话标题不能为空");
        this.markUpdated(this.userId);
    }

    /**
     * 更新模型。
     */
    public void updateModel(String model) {
        this.model = model;
        this.markUpdated(this.userId);
    }

    /**
     * 归档会话（软删除）。
     */
    public void archive() {
        if (this.status == SessionStatusDomainAggregate.ARCHIVED) {
            return;
        }
        this.status = SessionStatusDomainAggregate.ARCHIVED;
        this.markUpdated(this.userId);
    }

    /**
     * 恢复归档会话。
     */
    public void restore() {
        if (this.status == SessionStatusDomainAggregate.ACTIVE) {
            return;
        }
        this.status = SessionStatusDomainAggregate.ACTIVE;
        this.markUpdated(this.userId);
    }

    /**
     * 删除会话（软删除标记）。
     */
    public void delete() {
        this.status = SessionStatusDomainAggregate.DELETED;
        this.markDeleted(this.userId);
    }

    /**
     * 添加用户消息。
     */
    public ChatMessageDomainAggregate addUserMessage(String content) {
        return addMessage(MessageRoleDomainValueObj.USER, content, null);
    }

    /**
     * 添加助手消息。
     */
    public ChatMessageDomainAggregate addAssistantMessage(String content, Integer tokens) {
        return addMessage(MessageRoleDomainValueObj.ASSISTANT, content, tokens);
    }

    /**
     * 添加系统消息。
     */
    public ChatMessageDomainAggregate addSystemMessage(String content) {
        return addMessage(MessageRoleDomainValueObj.SYSTEM, content, null);
    }

    /**
     * 内部添加消息。
     */
    private ChatMessageDomainAggregate addMessage(MessageRoleDomainValueObj role, String content, Integer tokens) {
        ChatMessageDomainAggregate message = new ChatMessageDomainAggregate(
                MessageIdDomainValueObj.newId(),
                this.id,
                role,
                textRequired(content, "消息内容不能为空"),
                tokens,
                null
        );
        message.markCreated(this.userId);
        this.messages.add(message);
        this.messageCount = this.messages.size();
        this.markUpdated(this.userId);
        return message;
    }

    /**
     * 获取消息列表（不可变视图）。
     */
    public List<ChatMessageDomainAggregate> getMessages() {
        return Collections.unmodifiableList(this.messages);
    }

    /**
     * 获取最近 N 条消息（用于上下文构建）。
     */
    public List<ChatMessageDomainAggregate> getRecentMessages(int limit) {
        int from = Math.max(0, this.messages.size() - limit);
        return this.messages.subList(from, this.messages.size());
    }

    /**
     * 是否处于活跃状态。
     */
    public boolean isActive() {
        return this.status == SessionStatusDomainAggregate.ACTIVE;
    }

    /**
     * 是否已归档。
     */
    public boolean isArchived() {
        return this.status == SessionStatusDomainAggregate.ARCHIVED;
    }

    /**
     * 是否已删除。
     */
    public boolean isDeleted() {
        return this.status == SessionStatusDomainAggregate.DELETED;
    }

    /**
     * 验证当前用户是否为会话拥有者。
     */
    public boolean isOwnedBy(String userId) {
        return Objects.equals(this.userId, userId);
    }

    /**
     * 内部用：重建时设置消息列表（由仓储/组装器调用）。
     */
    public void setMessagesInternal(List<ChatMessageDomainAggregate> messages) {
        this.messages.clear();
        if (messages != null) {
            this.messages.addAll(messages);
        }
        this.messageCount = this.messages.size();
    }

    private static String textRequired(String value, String errorMessage) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(errorMessage);
        }
        return value;
    }
}