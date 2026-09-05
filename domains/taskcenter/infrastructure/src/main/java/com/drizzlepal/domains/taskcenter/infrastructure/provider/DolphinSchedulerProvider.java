package com.drizzlepal.domains.taskcenter.infrastructure.provider;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;
import com.drizzlepal.domains.taskcenter.infrastructure.config.properties.TaskCenterProperties;

/** DolphinScheduler 调度器实现。 */
public class DolphinSchedulerProvider implements SchedulerProvider {

    private final TaskExecutionService taskExecutionService;
    private final TaskCenterProperties properties;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DolphinSchedulerProvider(TaskExecutionService taskExecutionService, TaskCenterProperties properties) {
        this.taskExecutionService = taskExecutionService;
        this.properties = properties;
    }

    @Override
    public SchedulerProviderType getProviderType() {
        return SchedulerProviderType.DOLPHIN;
    }

    @Override
    public Set<TaskType> supportedTaskTypes() {
        return EnumSet.of(TaskType.CRON, TaskType.ONCE, TaskType.MANUAL);
    }

    @Override
    public String register(TaskDefinition taskDefinition) {
        ensureConfigured();
        postJson("/api/projects", "{\"projectName\":\"" + escape(properties.getDolphin().getProjectName())
                + "\",\"description\":\"drizzlepal taskcenter\"}");
        String processDefinition = "{\"name\":\"" + escape(taskDefinition.getName()) + "\",\"description\":\""
                + escape(taskDefinition.getDescription() == null ? "" : taskDefinition.getDescription())
                + "\",\"taskRelationList\":[],\"taskDefinitionList\":[{\"name\":\"task-center-http\","
                + "\"taskType\":\"HTTP\",\"description\":\"taskcenter callback\"}]}";
        postJson("/api/process-definition/save", processDefinition);
        return taskDefinition.getCode();
    }

    @Override
    public String update(TaskDefinition taskDefinition) {
        return register(taskDefinition);
    }

    @Override
    public void unregister(TaskDefinition taskDefinition) {
        ensureConfigured();
    }

    @Override
    public String trigger(TaskDefinition taskDefinition, String requestJson) {
        taskExecutionService.run(taskDefinition.getCode(), requestJson, "SCHEDULED", null);
        return taskDefinition.getCode();
    }

    @Override
    public void cancel(TaskExecution taskExecution) {
        // DolphinScheduler 的实例取消通常依赖具体实例编号；当前任务中心以本地执行记录为准。
    }

    private void ensureConfigured() {
        if (properties.getDolphin().getBaseUrl() == null || properties.getDolphin().getBaseUrl().isBlank()) {
            throw new IllegalStateException("DolphinScheduler baseUrl 未配置");
        }
    }

    private JsonNode postJson(String path, String json) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getDolphin().getBaseUrl() + path))
                    .timeout(Duration.ofSeconds(60)).header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return objectMapper.readTree(response.body());
        } catch (Exception ex) {
            throw new IllegalStateException("DolphinScheduler 调用失败: " + path, ex);
        }
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\"", "\\\"");
    }

}
