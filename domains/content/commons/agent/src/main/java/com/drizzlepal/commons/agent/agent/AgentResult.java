package com.drizzlepal.commons.agent.agent;

import com.drizzlepal.commons.agent.session.Session;

/**
 * Agent 执行结果。
 */
public class AgentResult {

    /** 最终回复文本 */
    private final String text;

    /** 运行的会话 */
    private final Session session;

    /** 迭代次数 */
    private final int iterations;

    /** 是否因达到最大迭代次数而停止 */
    private final boolean maxIterationsReached;

    /** 是否因工具调用耗尽（无 tool_calls）而正常结束 */
    private final boolean completed;

    /**
     * 构造执行结果。
     *
     * @param text
     *        最终回复
     * @param session
     *        会话
     * @param iterations
     *        迭代次数
     * @param maxIterationsReached
     *        是否达到最大迭代
     * @param completed
     *        是否正常完成
     */
    public AgentResult(String text, Session session, int iterations, boolean maxIterationsReached, boolean completed) {
        this.text = text;
        this.session = session;
        this.iterations = iterations;
        this.maxIterationsReached = maxIterationsReached;
        this.completed = completed;
    }

    public String getText() {
        return text;
    }

    public Session getSession() {
        return session;
    }

    public int getIterations() {
        return iterations;
    }

    public boolean isMaxIterationsReached() {
        return maxIterationsReached;
    }

    public boolean isCompleted() {
        return completed;
    }

    @Override
    public String toString() {
        return "AgentResult{iterations=" + iterations + ", completed=" + completed + ", maxIterationsReached="
                + maxIterationsReached + "}";
    }
}
