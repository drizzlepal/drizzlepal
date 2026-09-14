package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeType;
import com.drizzlepal.domains.workflow.infrastructure.config.properties.WorkflowProperties;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 工作流执行器（基础设施层实现）。
 *
 * <p>
 * 负责按拓扑顺序执行 DAG 节点，支持四类节点：
 * <ul>
 * <li>AGENT - 调用 LLM（OpenAI 兼容接口）</li>
 * <li>HTTP - 调用外部 HTTP 接口</li>
 * <li>DELAY - 定时等待</li>
 * <li>MANUAL - 阻塞等待人工审批</li>
 * </ul>
 * 执行过程： 1. 扫描所有可运行的节点（入度满足：上游全部成功） 2. 并行执行同层级的可运行节点 3. 节点完成后检查下游节点是否可运行 4.
 * MANUAL 节点阻塞实例，等待外部审批后继续 5. 任一节点失败则标记实例失败
 * </p>
 */
@Component
public class WorkflowExecutor {

    private final RestClient restClient;
    private final ExecutorService nodeExecutor = Executors.newFixedThreadPool(8);
    private final WorkflowProperties properties;

    // 节点执行器注册表
    private final Map<WorkflowNodeType, NodeExecutor> executorRegistry = new ConcurrentHashMap<>();

    // 当前 execute() 调用中已提交但未完成的任务数
    private final AtomicInteger inFlight = new AtomicInteger();

    /**
     * 构造工作流执行器。
     *
     * @param restClientBuilder
     *        REST 客户端构建器
     * @param properties
     *        工作流配置属性
     */
    public WorkflowExecutor(RestClient.Builder restClientBuilder, WorkflowProperties properties) {
        this.restClient = restClientBuilder.build();
        this.properties = properties;

        // 注册节点执行器
        executorRegistry.put(WorkflowNodeType.AGENT, this::executeAgentNode);
        executorRegistry.put(WorkflowNodeType.HTTP, this::executeHttpNode);
        executorRegistry.put(WorkflowNodeType.DELAY, this::executeDelayNode);
        executorRegistry.put(WorkflowNodeType.MANUAL, this::executeManualNode);
    }

    /**
     * 执行工作流实例（阻塞直到实例达到终态或阻塞态）。
     *
     * <p>
     * 具备幂等性：重复调用会继续推进所有当前可运行的 PENDING 节点， 因此 MANUAL 审批通过后再次调用即从被阻塞节点继续执行下游。
     * </p>
     */
    public void execute(WorkflowInstance instance) {
        LogUtils.interfaceLog("工作流执行开始 instanceId={} code={}", instance.getId(), instance.getCode());

        inFlight.set(0);
        try {
            // 扫描所有可运行的节点并提交
            for (var execution : instance.getNodeExecutionList()) {
                if (instance.canExecuteNode(execution.getNodeKey())) {
                    submitNodeExecution(instance, execution.getNodeKey());
                }
            }

            // 等待所有已提交节点执行完毕（含阻塞态人工节点）
            waitForCompletion(instance);

            // 最终状态评估
            instance.evaluateStatus();
            LogUtils.interfaceLog("工作流执行结束 instanceId={} status={}", instance.getId(), instance.getStatus());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("工作流执行被中断", e);
        } catch (Exception e) {
            LogUtils.error("工作流执行异常 instanceId={}", instance.getId(), e);
            throw new RuntimeException("工作流执行失败: " + e.getMessage(), e);
        }
    }

    /**
     * 提交节点执行（异步）。
     */
    private void submitNodeExecution(WorkflowInstance instance, String nodeKey) {
        var execution = instance.getNodeExecution(nodeKey);
        if (execution == null || execution.getStatus() != WorkflowNodeExecutionStatus.PENDING) {
            return;
        }

        // 检查是否可执行
        if (!instance.canExecuteNode(nodeKey)) {
            return;
        }

        // 标记运行中
        instance.startNodeExecution(nodeKey);
        inFlight.incrementAndGet();

        // 异步执行
        nodeExecutor.submit(() -> {
            try {
                var nodeType = WorkflowNodeType.valueOf(execution.getNodeType());
                var executor = executorRegistry.get(nodeType);
                if (executor == null) {
                    throw new IllegalStateException("不支持的节点类型: " + nodeType);
                }
                executor.execute(instance, execution.getNodeKey(), execution.getNodeConfig());
            } catch (Exception e) {
                LogUtils.error("节点执行异常 instanceId={} nodeKey={}", instance.getId(), execution.getNodeKey(), e);
                // 节点执行失败，标记失败
                instance.failNodeExecution(execution.getNodeKey(), e.getMessage());
            } finally {
                inFlight.decrementAndGet();
            }
        });
    }

    /**
     * 等待所有已提交节点执行完毕。
     */
    private void waitForCompletion(WorkflowInstance instance) throws InterruptedException {
        while (inFlight.get() > 0) {
            Thread.sleep(100);
        }
    }

    /**
     * 检查并触发后续节点执行。
     */
    private void checkAndTriggerNextNodes(WorkflowInstance instance, String completedNodeKey) {
        var nextKeys = instance.getNextNodeKeys(completedNodeKey);
        for (String nextKey : nextKeys) {
            if (instance.canExecuteNode(nextKey)) {
                submitNodeExecution(instance, nextKey);
            }
        }
    }

    // ========== 节点执行器实现 ==========

    @FunctionalInterface
    interface NodeExecutor {
        void execute(WorkflowInstance instance, String nodeKey, Map<String, Object> config) throws Exception;
    }

    /**
     * AGENT 节点：调用 OpenAI 兼容的 LLM 接口执行 Prompt。
     */
    private void executeAgentNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws InterruptedException {
        var prompt = (String) config.get("prompt");
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("AGENT 节点缺少 prompt");
        }

        var apiKey = properties.getLlmApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("LLM 未配置（需在环境变量中配置 LLM_API_KEY 后可用）");
        }

        LogUtils.interfaceLog("执行 AGENT 节点 instanceId={} nodeKey={} prompt={}", instance.getId(), nodeKey, prompt);

        var request = Map.of("model", properties.getLlmModel(), "messages",
                List.of(Map.of("role", "user", "content", prompt)), "stream", Boolean.FALSE);

        var response = restClient.post().uri(properties.getLlmBaseUrl() + "/chat/completions")
                .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json").body(request)
                .retrieve().onStatus(HttpStatusCode::isError, (req, resp) -> {
                    throw new IllegalStateException("LLM 调用失败 status=" + resp.getStatusCode().value());
                }).body(Map.class);

        var content = extractContent(response);

        var output = Map.<String, Object>of("result", content, "model", properties.getLlmModel());
        instance.completeNodeExecution(nodeKey, output);
        checkAndTriggerNextNodes(instance, nodeKey);
    }

    private String extractContent(Map<?, ?> response) {
        if (response == null) {
            throw new IllegalStateException("LLM 响应为空");
        }
        var choices = response.get("choices");
        if (choices instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
            var message = first.get("message");
            if (message instanceof Map<?, ?> m && m.get("content") != null) {
                return m.get("content").toString();
            }
        }
        throw new IllegalStateException("LLM 响应缺少 choices[0].message.content");
    }

    /**
     * HTTP 节点：调用外部 HTTP 接口。
     */
    private void executeHttpNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws InterruptedException {
        var method = ((String) config.getOrDefault("method", "GET")).toUpperCase();
        var url = (String) config.get("url");
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("HTTP 节点缺少 url");
        }
        var headers = (Map<String, String>) config.getOrDefault("headers", Map.of());
        var body = config.get("body");

        LogUtils.interfaceLog("执行 HTTP 节点 instanceId={} nodeKey={} {} {}", instance.getId(), nodeKey, method, url);

        var requestBuilder = restClient.method(org.springframework.http.HttpMethod.valueOf(method)).uri(url);

        for (var entry : headers.entrySet()) {
            requestBuilder.header(entry.getKey(), entry.getValue());
        }

        if (body != null && !"GET".equals(method) && !"HEAD".equals(method)) {
            if (body instanceof Map || body instanceof List) {
                requestBuilder.header("Content-Type", "application/json");
                requestBuilder.body(body);
            } else {
                requestBuilder.body(body.toString());
            }
        }

        var response = requestBuilder.retrieve().onStatus(HttpStatusCode::isError, (req, resp) -> {
            throw new IllegalStateException("HTTP 节点调用失败 status=" + resp.getStatusCode().value());
        }).toEntity(String.class);

        LogUtils.interfaceLog("HTTP 节点完成 instanceId={} nodeKey={} status={}", instance.getId(), nodeKey,
                response.getStatusCode().value());

        var output = Map.of("statusCode", response.getStatusCode().value(), "body", response.getBody(), "headers",
                response.getHeaders().toSingleValueMap());
        instance.completeNodeExecution(nodeKey, output);
        checkAndTriggerNextNodes(instance, nodeKey);
    }

    /**
     * DELAY 节点：定时等待。
     */
    private void executeDelayNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config)
            throws InterruptedException {
        var seconds = ((Number) config.getOrDefault("seconds", 0)).longValue();
        if (seconds < 0) {
            throw new IllegalArgumentException("DELAY 节点 seconds 不能为负数");
        }

        LogUtils.interfaceLog("执行 DELAY 节点 instanceId={} nodeKey={} seconds={}", instance.getId(), nodeKey, seconds);

        Thread.sleep(TimeUnit.SECONDS.toMillis(seconds));

        var output = Map.<String, Object>of("sleepSeconds", (double) seconds);
        instance.completeNodeExecution(nodeKey, output);
        checkAndTriggerNextNodes(instance, nodeKey);
    }

    /**
     * MANUAL 节点：阻塞等待人工审批。
     */
    private void executeManualNode(WorkflowInstance instance, String nodeKey, Map<String, Object> config) {
        LogUtils.interfaceLog("执行 MANUAL 节点 instanceId={} nodeKey={} 进入阻塞等待审批", instance.getId(), nodeKey);

        instance.blockNodeExecution(nodeKey);
        // 实例状态将变为 BLOCKED，主循环会退出等待
        // 审批通过后，外部调用 execute() 会继续执行后续节点
    }

    /**
     * 关闭执行器（应用关闭时调用）。
     */
    public void shutdown() {
        nodeExecutor.shutdown();
        try {
            if (!nodeExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
                nodeExecutor.shutdownNow();
            }
        } catch (InterruptedException e) {
            nodeExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}