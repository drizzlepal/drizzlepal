package com.drizzlepal.domains.taskcenter.infrastructure.config;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.infrastructure.config.AbstractInfrastructureConfig;
import com.drizzlepal.domains.taskcenter.application.SchedulerProviderRegistry;
import com.drizzlepal.domains.taskcenter.application.TaskDefinitionAdminService;
import com.drizzlepal.domains.taskcenter.application.TaskDefinitionAdminServiceImpl;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionServiceImpl;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandler;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandlerRegistry;
import com.drizzlepal.domains.taskcenter.application.support.DefaultTaskHandlerRegistry;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskDefinitionRepository;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskExecutionRepository;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskLogRepository;
import com.drizzlepal.domains.taskcenter.infrastructure.config.properties.TaskCenterProperties;
import com.drizzlepal.domains.taskcenter.infrastructure.provider.DefaultSchedulerProviderRegistry;
import com.drizzlepal.domains.taskcenter.infrastructure.provider.DefaultTaskHandler;
import com.drizzlepal.domains.taskcenter.infrastructure.provider.DolphinSchedulerProvider;
import com.drizzlepal.domains.taskcenter.infrastructure.provider.LocalSchedulerProvider;
import com.drizzlepal.domains.taskcenter.infrastructure.provider.XxlSchedulerProvider;

/** 任务中心应用配置。 */
@Configuration
@EnableConfigurationProperties(TaskCenterProperties.class)
public class TaskCenterApplicationConfig extends AbstractInfrastructureConfig {

    @Bean
    public ThreadPoolTaskScheduler taskCenterTaskScheduler(TaskCenterProperties properties) {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(properties.getLocal().getPoolSize());
        scheduler.setThreadNamePrefix("taskcenter-local-");
        scheduler.initialize();
        return scheduler;
    }

    @Bean
    public TaskHandler defaultTaskHandler(DomainLogger domainLogger) {
        return new DefaultTaskHandler(domainLogger);
    }

    @Bean
    public TaskHandlerRegistry taskHandlerRegistry(List<TaskHandler> taskHandlers) {
        Map<String, TaskHandler> handlerMap = new ConcurrentHashMap<>();
        for (TaskHandler taskHandler : taskHandlers) {
            handlerMap.put(taskHandler.getName(), taskHandler);
        }
        return new DefaultTaskHandlerRegistry(handlerMap);
    }

    @Bean
    public LocalSchedulerProvider localSchedulerProvider(ThreadPoolTaskScheduler taskCenterTaskScheduler,
            TaskExecutionService taskExecutionService) {
        return new LocalSchedulerProvider(taskCenterTaskScheduler, taskExecutionService);
    }

    @Bean
    public XxlSchedulerProvider xxlSchedulerProvider(TaskExecutionService taskExecutionService,
            TaskCenterProperties properties) {
        return new XxlSchedulerProvider(taskExecutionService, properties);
    }

    @Bean
    public DolphinSchedulerProvider dolphinSchedulerProvider(TaskExecutionService taskExecutionService,
            TaskCenterProperties properties) {
        return new DolphinSchedulerProvider(taskExecutionService, properties);
    }

    @Bean
    public SchedulerProviderRegistry schedulerProviderRegistry(List<SchedulerProvider> schedulerProviders) {
        return new DefaultSchedulerProviderRegistry(schedulerProviders);
    }

    @Bean
    public TaskDefinitionAdminService taskDefinitionAdminService(TaskDefinitionRepository taskDefinitionRepository,
            SchedulerProviderRegistry schedulerProviderRegistry, DomainLogger domainLogger) {
        return new TaskDefinitionAdminServiceImpl(taskDefinitionRepository, schedulerProviderRegistry, domainLogger);
    }

    @Bean
    public TaskExecutionService taskExecutionService(TaskDefinitionRepository taskDefinitionRepository,
            TaskExecutionRepository taskExecutionRepository, TaskLogRepository taskLogRepository,
            TaskHandlerRegistry taskHandlerRegistry, DomainLogger domainLogger) {
        return new TaskExecutionServiceImpl(taskDefinitionRepository, taskExecutionRepository, taskLogRepository,
                taskHandlerRegistry, domainLogger);
    }

}
