package com.drizzlepal.commons.agent.agent;

import com.drizzlepal.commons.agent.session.Session;

/**
 * Agent 接口。
 *
 * <p>
 * Agent 是 harness 的核心抽象：接收用户输入，驱动 LLM 与工具的交互循环， 返回最终结果。
 * </p>
 */
public interface Agent {

    /**
     * 执行任务（同步）。
     *
     * @param input
     *        用户输入
     * @param session
     *        会话（null 则创建新会话）
     * @return 执行结果
     */
    AgentResult run(String input, Session session);

    /**
     * 执行任务并带回调。
     *
     * @param input
     *        用户输入
     * @param session
     *        会话（null 则创建新会话）
     * @param listener
     *        运行回调
     * @return 执行结果
     */
    AgentResult run(String input, Session session, AgentRunListener listener);
}
