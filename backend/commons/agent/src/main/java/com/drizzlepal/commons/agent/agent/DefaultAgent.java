package com.drizzlepal.commons.agent.agent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.drizzlepal.commons.agent.session.FileSessionStore;
import com.drizzlepal.commons.agent.session.Session;
import com.drizzlepal.commons.agent.session.SessionEvent;
import com.drizzlepal.commons.agent.tool.ToolExecutor;
import com.drizzlepal.commons.agent.tool.ToolRegistry;
import com.drizzlepal.commons.ai.client.AiClient;
import com.drizzlepal.commons.ai.model.ChatMessage;
import com.drizzlepal.commons.ai.model.ChatRequest;
import com.drizzlepal.commons.ai.model.ChatResponse;
import com.drizzlepal.commons.ai.model.ChatRole;
import com.drizzlepal.commons.ai.model.ToolCallRequest;
import com.drizzlepal.commons.ai.model.ToolDefinition;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 默认 Agent 实现（ReAct 循环）。
 *
 * <p>
 * 核心循环：
 * <ol>
 * <li>将用户输入 + 会话历史组装为 ChatRequest</li>
 * <li>调用 LLM（非流式）</li>
 * <li>如果响应包含 tool_calls → 执行工具 → 将结果追加到会话 → 回到步骤 1</li>
 * <li>如果响应不含 tool_calls → 返回最终文本</li>
 * <li>如果达到最大迭代次数 → 返回已收集的文本</li>
 * </ol>
 * </p>
 */
public class DefaultAgent implements Agent {

    /** 日志记录器。 */
    private static final Logger log = LoggerFactory.getLogger(DefaultAgent.class);

    /** AI 客户端，用于与大模型服务进行对话。 */
    private final AiClient aiClient;
    /** 工具注册中心，提供可用工具的查找与工具定义导出。 */
    private final ToolRegistry toolRegistry;
    /** 工具执行器，负责反序列化参数并执行具体工具调用。 */
    private final ToolExecutor toolExecutor;
    /** Agent 配置，包含模型、温度、最大迭代次数等运行参数。 */
    private final AgentConfig config;
    /** 会话持久化存储，为 null 时不进行会话持久化。 */
    private final FileSessionStore sessionStore;

    /**
     * 构造默认 Agent。
     *
     * @param aiClient
     *        AI 客户端
     * @param toolRegistry
     *        工具注册中心
     * @param toolExecutor
     *        工具执行器
     * @param config
     *        Agent 配置
     * @param sessionStore
     *        会话持久化存储（可选，null 则不持久化）
     */
    public DefaultAgent(AiClient aiClient, ToolRegistry toolRegistry, ToolExecutor toolExecutor, AgentConfig config,
            FileSessionStore sessionStore) {
        this.aiClient = aiClient;
        this.toolRegistry = toolRegistry;
        this.toolExecutor = toolExecutor;
        this.config = config;
        this.sessionStore = sessionStore;
    }

    @Override
    public AgentResult run(String input, Session session) {
        return run(input, session, AgentRunListener.NOOP);
    }

    @Override
    public AgentResult run(String input, Session session, AgentRunListener listener) {
        session = initSession(session);
        session.append(new SessionEvent(SessionEvent.EventType.USER_MESSAGE, Map.of("content", input)));

        String finalText = "";
        boolean maxIterationsReached = false;
        int completedIterations = 0;

        for (int iteration = 1; iteration <= config.getMaxIterations(); iteration++) {
            completedIterations = iteration;
            log.debug("Agent 迭代 {}/{} session={}", iteration, config.getMaxIterations(), session.getId());

            ChatResponse response = callLlm(session, iteration, listener);

            if (response.getContent() != null && !response.getContent().isEmpty()) {
                finalText = response.getContent();
                listener.onTextDelta(finalText);
                session.append(
                        new SessionEvent(SessionEvent.EventType.ASSISTANT_MESSAGE, Map.of("content", finalText)));
            }

            if (!response.hasToolCalls()) {
                listener.onIterationEnd(iteration, false);
                break;
            }

            executeToolCalls(response.getToolCalls(), session, listener);
            listener.onIterationEnd(iteration, true);
            persistSession(session);

            if (iteration >= config.getMaxIterations()) {
                maxIterationsReached = true;
                log.warn("Agent 达到最大迭代次数 session={}", session.getId());
            }
        }

        AgentResult result = new AgentResult(finalText, session, completedIterations, maxIterationsReached,
                !maxIterationsReached);
        listener.onComplete(result);
        return result;
    }

    private Session initSession(Session session) {
        if (session != null) {
            return session;
        }
        Session newSession = new Session();
        for (var entry : config.getSessionMetadata().entrySet()) {
            newSession.setMetadata(entry.getKey(), entry.getValue());
        }
        return newSession;
    }

    private ChatResponse callLlm(Session session, int iteration, AgentRunListener listener) {
        try {
            return aiClient.chat(buildRequest(session));
        } catch (Exception e) {
            log.error("LLM 调用失败 iteration={}", iteration, e);
            listener.onError(e);
            throw new RuntimeException("LLM 调用失败: " + e.getMessage(), e);
        }
    }

    private void executeToolCalls(List<ToolCallRequest> toolCalls, Session session, AgentRunListener listener) {
        for (ToolCallRequest tc : toolCalls) {
            listener.onToolCallStart(tc.getName(), tc.getArguments());
            session.append(new SessionEvent(SessionEvent.EventType.TOOL_CALL,
                    Map.of("id", tc.getId(), "name", tc.getName(), "arguments", tc.getArguments())));

            String result = toolExecutor.execute(tc.getName(), tc.getArguments());

            listener.onToolCallEnd(tc.getName(), result);
            session.append(new SessionEvent(SessionEvent.EventType.TOOL_RESULT,
                    Map.of("id", tc.getId(), "name", tc.getName(), "result", result)));
        }
    }

    private void persistSession(Session session) {
        if (sessionStore == null) {
            return;
        }
        try {
            sessionStore.save(session);
        } catch (Exception e) {
            log.warn("会话持久化失败 session={}", session.getId(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private ChatRequest buildRequest(Session session) {
        ChatRequest request = new ChatRequest();
        request.setProvider(config.getProvider());
        request.setModel(config.getModel());
        request.setTemperature(config.getTemperature());
        request.setMaxTokens(config.getMaxTokens());
        request.setStream(false);

        List<ChatMessage> messages = new ArrayList<>();
        messages.add(new ChatMessage(ChatRole.SYSTEM, config.getSystemPrompt()));

        for (SessionEvent event : session.getEvents()) {
            switch (event.getType()) {
                case USER_MESSAGE -> {
                    Map<String, Object> data = (Map<String, Object>) event.getData();
                    messages.add(new ChatMessage(ChatRole.USER, (String) data.get("content")));
                }
                case ASSISTANT_MESSAGE -> {
                    Map<String, Object> data = (Map<String, Object>) event.getData();
                    messages.add(new ChatMessage(ChatRole.ASSISTANT, (String) data.get("content")));
                }
                case TOOL_RESULT -> {
                    Map<String, Object> data = (Map<String, Object>) event.getData();
                    messages.add(ChatMessage.toolResult((String) data.get("id"), (String) data.get("result")));
                }
                default -> {
                    // TOOL_CALL 和 ITERATION_END 不转为消息
                }
            }
        }

        request.setMessages(messages);

        List<ToolDefinition> tools = new ArrayList<>(toolRegistry.toDefinitions());
        tools.addAll(config.getExtraTools());
        if (!tools.isEmpty()) {
            request.setTools(tools);
        }

        return request;
    }
}
