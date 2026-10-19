package com.drizzlepal.domains.workflow.domain.port;

import java.io.Serializable;

/**
 * Agent 流式执行过程中的增量事件：携带一段增量文本，并标记该段是否为最后一帧。
 *
 * @see AgentExecutionPort#executeStream(AgentExecutionRequest,
 *      AgentStreamListener)
 */
public class AgentStreamEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String delta;

    private final boolean last;

    /**
     * 构造流式增量事件。
     *
     * @param delta
     *        增量文本，可为空串
     * @param last
     *        是否为最后一帧
     */
    public AgentStreamEvent(String delta, boolean last) {
        this.delta = delta == null ? "" : delta;
        this.last = last;
    }

    public String getDelta() {
        return delta;
    }

    public boolean isLast() {
        return last;
    }
}