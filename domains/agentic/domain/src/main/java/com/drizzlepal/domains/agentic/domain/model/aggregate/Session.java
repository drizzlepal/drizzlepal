package com.drizzlepal.domains.agentic.domain.model.aggregate;

import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.MessageRole;
import com.drizzlepal.domains.agentic.domain.model.valueobject.ProviderId;
import com.drizzlepal.domains.agentic.domain.model.valueobject.SessionId;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;

import java.time.LocalDateTime;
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
public class Session extends AbstractAuditableAggregate {

    private SessionId id;

    private String title;

    private ProviderId providerId;

    private String model;

    private String userId;

    private SessionStatus status;

    private int messageCount;

    private final List<ChatMessage> messages = new ArrayList<>();

    /**
     * 全字段构造。
     */
    public Session(SessionId id, String title, ProviderId providerId, String model,
                   String userId, SessionStatus status, int messageCount) {
        this.id = id;
        this.title = textRequired(title, "会话标题不能为空");
        this.providerId = providerId;
        this.model = model;
        this.userId = textRequired(userId, "用户ID不能为空");
        this.status = status != null ? status : SessionStatus.ACTIVE;
        this.messageCount = Math.max(messageCount, 0);
    }

    /**
     * 创建新会话。
     */
    public static Session create(String title, ProviderId providerId, String model, String userId) {
        Session session = new Session(
                SessionId.newId(),
                title,
                providerId,
                model,
                userId,
                SessionStatus.ACTIVE,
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
        if (this.status == SessionStatus.ARCHIVED) {
            return;
        }
        this.status = SessionStatus.ARCHIVED;
        this.markUpdated(this.userId);
    }

    /**
     * 恢复归档会话。
     */
    public void restore() {
        if (this.status == SessionStatus.ACTIVE) {
            return;
        }
        this.status = SessionStatus.ACTIVE;
        this.markUpdated(this.userId);
    }

    /**
     * 删除会话（软删除标记）。
     */
    public void delete() {
        this.status = SessionStatus.DELETED;
        this.markDeleted(this.userId);
    }

    /**
     * 添加用户消息。
     */
    public ChatMessage addUserMessage(String content) {
        return addMessage(MessageRole.USER, content, null);
    }

    /**
     * 添加助手消息。
     */
    public ChatMessage addAssistantMessage(String content, Integer tokens) {
        return addMessage(MessageRole.ASSISTANT, content, tokens);
    }

    /**
     * 添加系统消息。
     */
    public ChatMessage addSystemMessage(String content) {
        return addMessage(MessageRole.SYSTEM, content, null);
    }

    /**
     * 内部添加消息。
     */
    private ChatMessage addMessage(MessageRole role, String content, Integer tokens) {
        ChatMessage message = new ChatMessage(
                MessageId.newId(),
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
    public List<ChatMessage> getMessages() {
        return Collections.unmodifiableList(this.messages);
    }

    /**
     * 获取最近 N 条消息（用于上下文构建）。
     */
    public List<ChatMessage> getRecentMessages(int limit) {
        int from = Math.max(0, this.messages.size() - limit);
        return this.messages.subList(from, this.messages.size());
    }

    /**
     * 是否处于活跃状态。
     */
    public boolean isActive() {
        return this.status == SessionStatus.ACTIVE;
    }

    /**
     * 是否已归档。
     */
    public boolean isArchived() {
        return this.status == SessionStatus.ARCHIVED;
    }

    /**
     * 是否已删除。
     */
    public boolean isDeleted() {
        return this.status == SessionStatus.DELETED;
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
    public void setMessagesInternal(List<ChatMessage> messages) {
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