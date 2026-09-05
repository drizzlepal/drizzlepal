package com.drizzlepal.domains.taskcenter.infrastructure.provider;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;

import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;

/** 本地调度器：内存定时执行。 */
public class LocalSchedulerProvider implements SchedulerProvider {

    private final ThreadPoolTaskScheduler taskScheduler;
    private final TaskExecutionService taskExecutionService;
    private final Map<String, java.util.concurrent.ScheduledFuture<?>> scheduledFutureMap = new ConcurrentHashMap<>();

    public LocalSchedulerProvider(ThreadPoolTaskScheduler taskScheduler, TaskExecutionService taskExecutionService) {
        this.taskScheduler = taskScheduler;
        this.taskExecutionService = taskExecutionService;
    }

    @Override
    public SchedulerProviderType getProviderType() {
        return SchedulerProviderType.LOCAL;
    }

    @Override
    public Set<TaskType> supportedTaskTypes() {
        return EnumSet.allOf(TaskType.class);
    }

    @Override
    public String register(TaskDefinition taskDefinition) {
        if (!taskDefinition.isEnabled()) {
            return taskDefinition.getId().getValue();
        }
        cancelScheduled(taskDefinition.getCode());
        if (taskDefinition.getTaskType() == TaskType.MANUAL) {
            return taskDefinition.getCode();
        }
        java.util.concurrent.ScheduledFuture<?> future = taskScheduler.schedule(() -> taskExecutionService
                .run(taskDefinition.getCode(), taskDefinition.getParameterJson(), "SCHEDULED", null),
                triggerContext -> {
                    java.time.Instant now = triggerContext.getClock().instant();
                    if (taskDefinition.getCronExpression() == null || taskDefinition.getCronExpression().isBlank()) {
                        return now;
                    }
                    CronTrigger cronTrigger = new CronTrigger(taskDefinition.getCronExpression());
                    return cronTrigger.nextExecution(triggerContext);
                });
        if (future != null) {
            scheduledFutureMap.put(taskDefinition.getCode(), future);
        }
        return taskDefinition.getCode();
    }

    @Override
    public String update(TaskDefinition taskDefinition) {
        return register(taskDefinition);
    }

    @Override
    public void unregister(TaskDefinition taskDefinition) {
        cancelScheduled(taskDefinition.getCode());
    }

    @Override
    public String trigger(TaskDefinition taskDefinition, String requestJson) {
        return taskExecutionService.run(taskDefinition.getCode(), requestJson, "MANUAL", null).getId();
    }

    @Override
    public void cancel(TaskExecution taskExecution) {
        cancelScheduled(taskExecution.getTaskDefinitionCode());
    }

    private void cancelScheduled(String taskCode) {
        java.util.concurrent.ScheduledFuture<?> future = scheduledFutureMap.remove(taskCode);
        if (future != null) {
            future.cancel(false);
        }
    }

}
