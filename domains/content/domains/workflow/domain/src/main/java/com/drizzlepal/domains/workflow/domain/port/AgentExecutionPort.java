package com.drizzlepal.domains.workflow.domain.port;

/**
 * Agent 节点执行端口：封装 LLM/智能体的调用边界，同时支持单次请求与流式请求。
 *
 * <p>
 * 对应 Agent 工作流节点的领域契约，两个维度固定：
 * <ul>
 * <li>工具白名单：实现必须仅允许 {@link AgentExecutionRequest#getAllowedTools()}
 * 中的工具，其余一律拦截（程序层兜底，不依赖提示词）；</li>
 * <li>最大步数：实现必须将决策循环控制在 {@link AgentExecutionRequest#getMaxSteps()} 步以内。</li>
 * </ul>
 * 具体实现（真实 LLM 调用 / 复用 commons.agent 智能体循环）后续接入；当前默认由基础设施提供确定性占位实现。
 * </p>
 */
public interface AgentExecutionPort {

    /**
     * 单次请求：完成一次 Agent 交互并返回最终输出。
     *
     * @param request
     *        执行请求
     * @return 最终结果
     */
    AgentExecutionResult execute(AgentExecutionRequest request);

    /**
     * 流式请求：通过监听器逐帧接收增量输出，最终回调完成或失败。
     *
     * @param request
     *        执行请求
     * @param listener
     *        结果监听器
     */
    void executeStream(AgentExecutionRequest request, AgentStreamListener listener);
}