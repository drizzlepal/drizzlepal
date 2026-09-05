package com.drizzlepal.domains.taskcenter.infrastructure.provider;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;
import com.drizzlepal.domains.taskcenter.infrastructure.config.properties.TaskCenterProperties;

/** XXL-Job 调度器实现。 */
public class XxlSchedulerProvider implements SchedulerProvider {

    private final TaskExecutionService taskExecutionService;
    private final TaskCenterProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public XxlSchedulerProvider(TaskExecutionService taskExecutionService, TaskCenterProperties properties) {
        this.taskExecutionService = taskExecutionService;
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder().cookieHandler(new CookieManager())
                .connectTimeout(Duration.ofSeconds(20)).build();
    }

    @Override
    public SchedulerProviderType getProviderType() {
        return SchedulerProviderType.XXL;
    }

    @Override
    public Set<TaskType> supportedTaskTypes() {
        return EnumSet.of(TaskType.CRON, TaskType.ONCE, TaskType.MANUAL);
    }

    @Override
    public String register(TaskDefinition taskDefinition) {
        login();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("jobGroup", String.valueOf(properties.getXxl().getJobGroupId()));
        form.add("jobDesc", taskDefinition.getName());
        form.add("author", properties.getXxl().getAuthor());
        form.add("scheduleType",
                taskDefinition.getTaskType() == TaskType.MANUAL ? "CRON" : taskDefinition.getTaskType().name());
        form.add("scheduleConf", taskDefinition.getCronExpression() == null ? "" : taskDefinition.getCronExpression());
        form.add("executorRouteStrategy", properties.getXxl().getRouteStrategy());
        form.add("misfireStrategy", "DO_NOTHING");
        form.add("executorHandler", properties.getXxl().getExecutorHandler());
        form.add("executorParam", taskDefinition.getCode());
        form.add("executorBlockStrategy", properties.getXxl().getBlockStrategy());
        form.add("executorTimeout", String.valueOf(properties.getXxl().getTimeout()));
        form.add("executorFailRetryCount", String.valueOf(properties.getXxl().getFailRetryCount()));
        form.add("glueType", "BEAN");
        form.add("glueRemark", taskDefinition.getName());
        form.add("jobStatus", taskDefinition.isEnabled() ? "1" : "0");
        JsonNode node = postForm("/jobinfo/add", form);
        return node.path("content").asText(taskDefinition.getCode());
    }

    @Override
    public String update(TaskDefinition taskDefinition) {
        login();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("id", taskDefinition.getProviderTaskId());
        form.add("jobGroup", String.valueOf(properties.getXxl().getJobGroupId()));
        form.add("jobDesc", taskDefinition.getName());
        form.add("author", properties.getXxl().getAuthor());
        form.add("scheduleType",
                taskDefinition.getTaskType() == TaskType.MANUAL ? "CRON" : taskDefinition.getTaskType().name());
        form.add("scheduleConf", taskDefinition.getCronExpression() == null ? "" : taskDefinition.getCronExpression());
        form.add("executorRouteStrategy", properties.getXxl().getRouteStrategy());
        form.add("misfireStrategy", "DO_NOTHING");
        form.add("executorHandler", properties.getXxl().getExecutorHandler());
        form.add("executorParam", taskDefinition.getCode());
        form.add("executorBlockStrategy", properties.getXxl().getBlockStrategy());
        form.add("executorTimeout", String.valueOf(properties.getXxl().getTimeout()));
        form.add("executorFailRetryCount", String.valueOf(properties.getXxl().getFailRetryCount()));
        form.add("glueType", "BEAN");
        form.add("glueRemark", taskDefinition.getName());
        form.add("jobStatus", taskDefinition.isEnabled() ? "1" : "0");
        JsonNode node = postForm("/jobinfo/update", form);
        return node.path("content").asText(taskDefinition.getProviderTaskId());
    }

    @Override
    public void unregister(TaskDefinition taskDefinition) {
        login();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("id", taskDefinition.getProviderTaskId());
        postForm("/jobinfo/remove", form);
    }

    @Override
    public String trigger(TaskDefinition taskDefinition, String requestJson) {
        taskExecutionService.run(taskDefinition.getCode(), requestJson, "SCHEDULED", null);
        return taskDefinition.getCode();
    }

    @Override
    public void cancel(TaskExecution taskExecution) {
        if (taskExecution.getTaskDefinitionId() == null) {
            return;
        }
    }

    private void login() {
        if (properties.getXxl().getAdminUrl() == null) {
            return;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("userName", properties.getXxl().getUsername());
        form.add("password", properties.getXxl().getPassword());
        postForm("/login", form);
    }

    private JsonNode postForm(String path, MultiValueMap<String, String> form) {
        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(properties.getXxl().getAdminUrl()).path(path).build().toUri();
            String body = form.entrySet().stream()
                    .flatMap(entry -> entry.getValue().stream().map(value -> entry.getKey() + "=" + encode(value)))
                    .reduce((left, right) -> left + "&" + right).orElse("");
            HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();
            HttpResponse<String> response = httpClient.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return objectMapper.readTree(response.body());
        } catch (Exception ex) {
            throw new IllegalStateException("XXL-Job 调用失败: " + path, ex);
        }
    }

    private String encode(String value) {
        try {
            return java.net.URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return value;
        }
    }

}
