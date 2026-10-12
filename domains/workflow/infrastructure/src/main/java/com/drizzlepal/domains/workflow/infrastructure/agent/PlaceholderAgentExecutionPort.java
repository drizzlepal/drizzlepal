package com.drizzlepal.domains.workflow.infrastructure.agent;

import java.util.Map;

import com.drizzlepal.domains.workflow.domain.port.AgentExecutionPort;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionRequest;
import com.drizzlepal.domains.workflow.domain.port.AgentExecutionResult;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamEvent;
import com.drizzlepal.domains.workflow.domain.port.AgentStreamListener;

/**
 * Agent 执行端口的确定性占位实现（回显提示词，不调用真实 LLM）。
 */
class PlaceholderAgentExecutionPort implements AgentExecutionPort {

    private static final String STREAM_FRAME = "这是流式占位输出";

    private static final String SINGLE_FRAME = "这是单次占位输出";

    @Override
    public AgentExecutionResult execute(AgentExecutionRequest request) {
        return new AgentExecutionResult(SINGLE_FRAME + "（提示词长度 " + request.getPrompt().length() + "）", Map.of(
                "placeholder", true, "maxSteps", request.getMaxSteps(), "allowedTools", request.getAllowedTools()));
    }

    @Override
    public void executeStream(AgentExecutionRequest request, AgentStreamListener listener) {
        listener.onChunk(new AgentStreamEvent(STREAM_FRAME, false));
        listener.onComplete(new AgentExecutionResult(STREAM_FRAME + "（提示词长度 " + request.getPrompt().length() + "）",
                Map.of("placeholder", true, "stream", true)));
    }
}
