package com.drizzlepal.commons.agent.agent;

/**
 * Agent 运行回调监听器（用于流式输出和过程观察）。
 */
public interface AgentRunListener {

    /**
     * 收到助手文本增量。
     *
     * @param delta
     *        本次增量文本
     */
    void onTextDelta(String delta);

    /**
     * 工具调用开始。
     *
     * @param toolName
     *        工具名称
     * @param arguments
     *        参数 JSON
     */
    void onToolCallStart(String toolName, String arguments);

    /**
     * 工具调用完成。
     *
     * @param toolName
     *        工具名称
     * @param result
     *        执行结果
     */
    void onToolCallEnd(String toolName, String result);

    /**
     * 迭代完成（一轮 loop 结束）。
     *
     * @param iteration
     *        当前迭代序号（从 1 开始）
     * @param hasMoreToolCalls
     *        是否还有待处理的工具调用
     */
    void onIterationEnd(int iteration, boolean hasMoreToolCalls);

    /**
     * Agent 运行结束。
     *
     * @param result
     *        执行结果
     */
    void onComplete(AgentResult result);

    /**
     * Agent 运行出错。
     *
     * @param error
     *        异常
     */
    void onError(Throwable error);

    /**
     * 空实现（默认不输出）。
     */
    AgentRunListener NOOP = new AgentRunListener() {
        @Override
        public void onTextDelta(String delta) {}

        @Override
        public void onToolCallStart(String toolName, String arguments) {}

        @Override
        public void onToolCallEnd(String toolName, String result) {}

        @Override
        public void onIterationEnd(int iteration, boolean hasMoreToolCalls) {}

        @Override
        public void onComplete(AgentResult result) {}

        @Override
        public void onError(Throwable error) {}
    };
}
