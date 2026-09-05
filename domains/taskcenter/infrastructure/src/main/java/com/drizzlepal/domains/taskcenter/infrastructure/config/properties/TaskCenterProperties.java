package com.drizzlepal.domains.taskcenter.infrastructure.config.properties;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;

/** 任务中心配置。 */
@ConfigurationProperties(prefix = "drizzlepal.taskcenter")
public class TaskCenterProperties {

    private SchedulerProviderType provider = SchedulerProviderType.LOCAL;

    private final Local local = new Local();

    private final Xxl xxl = new Xxl();

    private final Dolphin dolphin = new Dolphin();

    public SchedulerProviderType getProvider() {
        return provider;
    }

    public void setProvider(SchedulerProviderType provider) {
        this.provider = provider;
    }

    public Local getLocal() {
        return local;
    }

    public Xxl getXxl() {
        return xxl;
    }

    public Dolphin getDolphin() {
        return dolphin;
    }

    public static class Local {
        private int poolSize = 4;

        public int getPoolSize() {
            return poolSize;
        }

        public void setPoolSize(int poolSize) {
            this.poolSize = poolSize;
        }
    }

    public static class Xxl {
        private String adminUrl;
        private String username;
        private String password;
        private Integer jobGroupId;
        private String executorHandler = "taskCenterTaskHandler";
        private String author = "drizzlepal";
        private String routeStrategy = "FIRST";
        private String blockStrategy = "SERIAL_EXECUTION";
        private Integer timeout = 3600;
        private Integer failRetryCount = 0;
        private List<String> glueRemarkTags = List.of();

        public String getAdminUrl() {
            return adminUrl;
        }

        public void setAdminUrl(String adminUrl) {
            this.adminUrl = adminUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public Integer getJobGroupId() {
            return jobGroupId;
        }

        public void setJobGroupId(Integer jobGroupId) {
            this.jobGroupId = jobGroupId;
        }

        public String getExecutorHandler() {
            return executorHandler;
        }

        public void setExecutorHandler(String executorHandler) {
            this.executorHandler = executorHandler;
        }

        public String getAuthor() {
            return author;
        }

        public void setAuthor(String author) {
            this.author = author;
        }

        public String getRouteStrategy() {
            return routeStrategy;
        }

        public void setRouteStrategy(String routeStrategy) {
            this.routeStrategy = routeStrategy;
        }

        public String getBlockStrategy() {
            return blockStrategy;
        }

        public void setBlockStrategy(String blockStrategy) {
            this.blockStrategy = blockStrategy;
        }

        public Integer getTimeout() {
            return timeout;
        }

        public void setTimeout(Integer timeout) {
            this.timeout = timeout;
        }

        public Integer getFailRetryCount() {
            return failRetryCount;
        }

        public void setFailRetryCount(Integer failRetryCount) {
            this.failRetryCount = failRetryCount;
        }

        public List<String> getGlueRemarkTags() {
            return glueRemarkTags;
        }

        public void setGlueRemarkTags(List<String> glueRemarkTags) {
            this.glueRemarkTags = glueRemarkTags;
        }
    }

    public static class Dolphin {
        private String baseUrl;
        private String username;
        private String password;
        private String projectName = "drizzlepal-taskcenter";
        private String processDefinitionName = "taskcenter-task";
        private String tenantCode = "default";
        private String queueName = "default";
        private String workerGroup = "default";
        private Integer timeout = 3600;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getProjectName() {
            return projectName;
        }

        public void setProjectName(String projectName) {
            this.projectName = projectName;
        }

        public String getProcessDefinitionName() {
            return processDefinitionName;
        }

        public void setProcessDefinitionName(String processDefinitionName) {
            this.processDefinitionName = processDefinitionName;
        }

        public String getTenantCode() {
            return tenantCode;
        }

        public void setTenantCode(String tenantCode) {
            this.tenantCode = tenantCode;
        }

        public String getQueueName() {
            return queueName;
        }

        public void setQueueName(String queueName) {
            this.queueName = queueName;
        }

        public String getWorkerGroup() {
            return workerGroup;
        }

        public void setWorkerGroup(String workerGroup) {
            this.workerGroup = workerGroup;
        }

        public Integer getTimeout() {
            return timeout;
        }

        public void setTimeout(Integer timeout) {
            this.timeout = timeout;
        }
    }

}
