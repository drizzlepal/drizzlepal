package com.drizzlepal.domains.tag.infrastructure.controller.admin.dto;

import jakarta.validation.constraints.NotBlank;

public class TagMergeRequest {

    @NotBlank
    private String sourceId;

    @NotBlank
    private String targetId;

    public String getSourceId() {
        return sourceId;
    }

    public void setSourceId(String sourceId) {
        this.sourceId = sourceId;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

}
