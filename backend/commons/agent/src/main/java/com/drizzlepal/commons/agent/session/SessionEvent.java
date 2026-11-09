package com.drizzlepal.commons.agent.session;

import java.time.Instant;

/**
 * 会话事件基类。
 *
 * <p>
 * 每个事件代表会话中的一个原子操作（用户消息、助手回复、工具调用等）， 按时间顺序 append-only 追加到会话日志。
 * </p>
 */
public class SessionEvent {

    /** 事件类型 */
    private final EventType type;

    /** 事件时间 */
    private final Instant timestamp;

    /** 事件数据（JSON 结构化数据，具体格式由 type 决定） */
    private final Object data;

    /**
     * 事件类型枚举。
     */
    public enum EventType {

        /** 用户消息 */
        USER_MESSAGE,

        /** 助手消息（含文本和工具调用） */
        ASSISTANT_MESSAGE,

        /** 工具调用请求 */
        TOOL_CALL,

        /** 工具调用结果 */
        TOOL_RESULT,

        /** 迭代结束（一轮 agent loop 完成） */
        ITERATION_END
    }

    /**
     * 构造会话事件。
     *
     * @param type
     *        事件类型
     * @param timestamp
     *        事件时间
     * @param data
     *        事件数据
     */
    public SessionEvent(EventType type, Instant timestamp, Object data) {
        this.type = type;
        this.timestamp = timestamp;
        this.data = data;
    }

    /**
     * 创建指定时间的事件。
     *
     * @param type
     *        事件类型
     * @param data
     *        事件数据
     */
    public SessionEvent(EventType type, Object data) {
        this(type, Instant.now(), data);
    }

    /** 获取事件类型。 */
    public EventType getType() {
        return type;
    }

    /** 获取事件时间。 */
    public Instant getTimestamp() {
        return timestamp;
    }

    /** 获取事件数据。 */
    public Object getData() {
        return data;
    }

    @Override
    public String toString() {
        return "SessionEvent{type=" + type + ", timestamp=" + timestamp + "}";
    }
}
