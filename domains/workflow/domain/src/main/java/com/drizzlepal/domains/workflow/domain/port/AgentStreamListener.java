package com.drizzlepal.domains.workflow.domain.port;

/**
 * Agent 流式执行监听器：接收增量事件，并在完成或失败时获得最终通知。
 *
 * <p>
 * 实现方会在以下时序之一回调：<br>
 * 正常路径：{@code onChunk(...)... onComplete(result)}；<br>
 * 异常路径：{@code onChunk(...)... onError(throwable)}（随后不再回调完成）。
 * </p>
 */
public interface AgentStreamListener {

    /**
     * 接收一段增量输出。
     *
     * @param event
     *        增量事件
     */
    void onChunk(AgentStreamEvent event);

    /**
     * 流式执行完成。
     *
     * @param result
     *        最终结果
     */
    void onComplete(AgentExecutionResult result);

    /**
     * 流式执行失败。
     *
     * @param throwable
     *        失败原因
     */
    void onError(Throwable throwable);
}