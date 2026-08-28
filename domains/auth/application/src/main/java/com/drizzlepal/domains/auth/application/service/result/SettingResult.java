package com.drizzlepal.domains.auth.application.service.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.time.LocalDateTime;

public class SettingResult extends AbstractApplicationResult {

    private final String key;

    private final String scopeType;

    private final String scopeId;

    private final String valueJson;

    private final String createdBy;

    private final String updatedBy;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    public SettingResult(String key, String scopeType, String scopeId, String valueJson, String createdBy,
            String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.key = key;
        this.scopeType = scopeType;
        this.scopeId = scopeId;
        this.valueJson = valueJson;
        this.createdBy = createdBy;
        this.updatedBy = updatedBy;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getKey() {
        return key;
    }

    public String getScopeType() {
        return scopeType;
    }

    public String getScopeId() {
        return scopeId;
    }

    public String getValueJson() {
        return valueJson;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}
