package com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.TableName;
import com.drizzlepal.domains.common.infrastructure.persistence.dataobject.BaseAuditDO;

/** 任务执行数据对象。 */
@TableName("task_execution")
public class TaskExecutionDO extends BaseAuditDO {

    private String taskDefinitionId;

    private String taskDefinitionCode;

    private String triggerSource;

    private String status;

    private String requestJson;

    private String resultJson;

    private String errorMessage;

    private String providerExecutionId;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Long durationMillis;

    private Integer retryCount;

    public String getTaskDefinitionId() {
        return taskDefinitionId;
    }

    public void setTaskDefinitionId(String taskDefinitionId) {
        this.taskDefinitionId = taskDefinitionId;
    }

    public String getTaskDefinitionCode() {
        return taskDefinitionCode;
    }

    public void setTaskDefinitionCode(String taskDefinitionCode) {
        this.taskDefinitionCode = taskDefinitionCode;
    }

    public String getTriggerSource() {
        return triggerSource;
    }

    public void setTriggerSource(String triggerSource) {
        this.triggerSource = triggerSource;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRequestJson() {
        return requestJson;
    }

    public void setRequestJson(String requestJson) {
        this.requestJson = requestJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getProviderExecutionId() {
        return providerExecutionId;
    }

    public void setProviderExecutionId(String providerExecutionId) {
        this.providerExecutionId = providerExecutionId;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public Long getDurationMillis() {
        return durationMillis;
    }

    public void setDurationMillis(Long durationMillis) {
        this.durationMillis = durationMillis;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

}
