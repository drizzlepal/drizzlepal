package com.drizzlepal.commons.agent.session;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * 会话（append-only 事件日志）。
 *
 * <p>
 * 会话是 Agent 运行时的唯一事实来源。LLM 消息历史从事件日志派生， 而非单独存储。会话支持跨进程恢复。
 * </p>
 */
public class Session {

    /** 会话 ID */
    private final String id;

    /** 事件日志（不可变列表，仅通过 append 修改） */
    private final List<SessionEvent> events;

    /** 额外元数据（如 agent 名称、用户 ID 等） */
    private final java.util.Map<String, Object> metadata;

    /**
     * 创建新会话。
     */
    public Session() {
        this.id = UUID.randomUUID().toString();
        this.events = new ArrayList<>();
        this.metadata = new java.util.LinkedHashMap<>();
    }

    /**
     * 使用指定 ID 创建会话（用于恢复）。
     *
     * @param id
     *        会话 ID
     */
    public Session(String id) {
        this.id = id;
        this.events = new ArrayList<>();
        this.metadata = new java.util.LinkedHashMap<>();
    }

    /**
     * 追加事件。
     *
     * @param event
     *        会话事件
     */
    public void append(SessionEvent event) {
        events.add(event);
    }

    /**
     * 获取所有事件（不可变视图）。
     */
    public List<SessionEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }

    /**
     * 获取指定类型的所有事件。
     *
     * @param type
     *        事件类型
     * @return 匹配的事件列表
     */
    public List<SessionEvent> getEventsByType(SessionEvent.EventType type) {
        return events.stream().filter(e -> e.getType() == type).toList();
    }

    /**
     * 获取最近 N 个事件。
     *
     * @param count
     *        数量
     * @return 最近的事件列表
     */
    public List<SessionEvent> getRecentEvents(int count) {
        if (count >= events.size()) {
            return Collections.unmodifiableList(events);
        }
        return Collections.unmodifiableList(events.subList(events.size() - count, events.size()));
    }

    /**
     * 事件数量。
     */
    public int size() {
        return events.size();
    }

    /**
     * 是否为空。
     */
    public boolean isEmpty() {
        return events.isEmpty();
    }

    /**
     * 会话 ID。
     */
    public String getId() {
        return id;
    }

    /**
     * 元数据。
     */
    public java.util.Map<String, Object> getMetadata() {
        return metadata;
    }

    /**
     * 设置元数据。
     *
     * @param key
     *        键
     * @param value
     *        值
     */
    public void setMetadata(String key, Object value) {
        metadata.put(key, value);
    }
}
